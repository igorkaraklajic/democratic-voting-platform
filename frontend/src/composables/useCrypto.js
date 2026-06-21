import {sha256} from '@noble/hashes/sha2.js';
import {CryptoConstants} from './CryptoConstants.js';
import {bytesToHex, concatBytes} from '@noble/hashes/utils.js';

export class CryptoUtils {

    /**
     * Hashes a string using SHA-256 and returns a hex string.
     */
    static getHashValue(string) {
        const bytes = new TextEncoder().encode(string);
        const hash = sha256(bytes);
        return bytesToHex(hash);
    }

    /**
     * Modular Exponentiation: (a^b) % N
     * Uses the Square-and-Multiply algorithm for efficiency.
     */
    static Exp(base, exp, N) {
        if (N === 1n) return 0n;
        let sqrs=  BigInt(base % N);
        let res = 1n
        let exponent = BigInt(exp);
        while (exponent > 0n) {
            if (exponent % 2n === 1n) {
              res = (res * sqrs) % N;
                exponent = exponent - 1n
            }
            sqrs = (sqrs * sqrs) % N;
            exponent = exponent / 2n;
        }
        return res;
    }

    /**
     * Returns a secure number between [0, q-1] that avoid modulo bias
     *
     * @param {bigint} q
     * @returns {bigint}
     */
    static getSecureRandomBigInt(q) {
        const byteLength = (q.toString(16).length + 1) >> 1;
        const randomBytes = new Uint8Array(byteLength);
        while (true) {
            crypto.getRandomValues(randomBytes);
            let hex = '0x';
            for (const b of randomBytes) {
                hex += b.toString(16).padStart(2, '0');
            }
            const randomValue = BigInt(hex);
            if (randomValue < q) return randomValue;
        }
    }


    /**
     * Encrypts a vote choice (0 or 1) using multiplicative ElGamal
     * @param {bigint} m - The message (0n or 1n)
     * @param {bigint} h - The election public key
     * @returns {{x: bigint, y: bigint, r: bigint}}
     */
    static encryptOption(m, h) {
        const P = CryptoConstants.P;
        const G = CryptoConstants.G;
        const Q = CryptoConstants.Q;

        // Select Randomness r from Zq [cite: 42]
        const r = this.getSecureRandomBigInt(Q);

        // Compute x = g^r mod p
        const x = this.Exp(G, r, P);

        // Compute y = (h^r * g^m) mod p
        const hr = this.Exp(h, r, P);
        const gm = this.Exp(G, m, P);
        const y = (hr * gm) % P;

        return { x, y, r };
    }

    /**
     * Converts a BigInt into a Uint8Array (Big-Endian).
     * @param {bigint} bigint
     * @returns {Uint8Array}
     */
    static bigintToBytes(bigint) {
        let hex = bigint.toString(16);
        // Ensure even number of hex characters
        if (hex.length % 2 !== 0) {
            hex = '0' + hex;
        }
        const len = hex.length / 2;
        const u8 = new Uint8Array(len);
        for (let i = 0; i < len; i++) {
            u8[i] = parseInt(hex.substr(i * 2, 2), 16);
        }
        return u8;
    }


    /**
     * Hashes an array of BigInts and context strings securely into a BigInt mod Q
     * @param {bigint} electionId - Prevent replay attacks across different elections
     * @param {string} domainLabel - Prevent replay attacks between different types of ZKPs
     * @param {Array<bigint|string>} items - The commitments and context to hash
     * @returns {bigint}
     */
    static hashToBigIntModQ(electionId, domainLabel, items) {
        const byteArrays = [];

        // Enforce Domain Separation (injecting the purpose of the hash first)
        byteArrays.push(new TextEncoder().encode(domainLabel));

        // convert every item to structured bytes
        this.serializeAndPushItem(electionId.toString(), byteArrays);
        for (const item of items) {
            this.serializeAndPushItem(item, byteArrays);
        }

        // Concatenate all byte arrays natively
        const flatBytes = concatBytes(...byteArrays);

        // Hash via SHA-256
        const hashBytes = sha256(flatBytes);

        // Convert back to BigInt mod Q
        const hexString = bytesToHex(hashBytes);
        return BigInt('0x' + hexString) % CryptoConstants.Q;
    }

    /**
     * Serializes a single item (BigInt or string) with a 4-byte length prefix
     * and pushes the resulting byte arrays into the provided collection.
     * @param {bigint|string} item - The item to serialize
     * @param {Array<Uint8Array>} byteArrays - The target array collecting the bytes
     */
    static serializeAndPushItem(item, byteArrays) {
        if (typeof item === 'bigint') {
            const itemBytes = this.bigintToBytes(item);

            // eliminates structural ambiguity
            const lenBytes = new Uint8Array(4);
            new DataView(lenBytes.buffer).setUint32(0, itemBytes.length, false);

            byteArrays.push(lenBytes);
            byteArrays.push(itemBytes);
        } else if (typeof item === 'string') {
            const itemBytes = new TextEncoder().encode(item);
            const lenBytes = new Uint8Array(4);
            new DataView(lenBytes.buffer).setUint32(0, itemBytes.length, false);

            byteArrays.push(lenBytes);
            byteArrays.push(itemBytes);
        }
    }

    /**
     * Generates a generalized disjunctive ZKP that 'm' is within the range [min, max]
     * This method proves to the verifier that the encrypted value 'm' is strictly a member
     * of the valid options set {min, min+1, ..., max} without revealing which one it is.
     *
     * @params {bigint} electionId - Election data to be serialized and pushed to the hash
     * @params {bigint} m - The actual message value (must be between min and max)
     * @params {bigint} x - Public part of ElGamal: x = g^r (mod p)
     * @params {bigint} y - Encrypted vote value part of ElGamal: y = h^r * g^m (mod p)
     * @params {bigint} r - The randomness used in the ElGamal encryption
     * @params {bigint} h - The election public key
     * @params {number|bigint} min - The minimum allowable value in the selection choice range
     * @params {number|bigint} max - The maximum allowable value in the selection choice range
     *
     * @returns {Object} An object containing arrays of challenges (e) and responses (s) as strings:
     * { e: ["e_min", ..., "e_max"], s: ["s_min", ..., "s_max"] }
     */
    static generateGeneralizedDisjunctiveZkp(electionId, m, x, y, r, h, min, max) {
        const G = CryptoConstants.G;
        const Q = CryptoConstants.Q;

        const { w, a, b, e, s, realIndex} = this.generateDisjunctiveComponents(x, y, h, min, max, m, 0);

        const hashComponents = [
            BigInt(G),
            BigInt(h),
            BigInt(x),
            BigInt(y)
        ];

        // Concat all individual commitments into the hash array to bind them to the challenge
        for (let i = 0; i < a.length; i++) {
            hashComponents.push(BigInt(a[i]));
            hashComponents.push(BigInt(b[i]));
        }

        const E = this.hashToBigIntModQ(electionId, 'DISJUNCTIVE', hashComponents);

        // e_real = E - sum(e_fake) mod Q
        const realIndexNumber = Number(realIndex);
        let sumFakeE = 0n;
        for (let i = 0; i < a.length; i++) {
            if (i !== realIndexNumber) {
                sumFakeE = (sumFakeE + e[i]) % Q;
            }
        }

        e[realIndexNumber] = (E - sumFakeE + Q) % Q;
        s[realIndexNumber] = (w + (r * e[realIndexNumber])) % Q;

        return {
            e: e.map(val => val.toString()),
            s: s.map(val => val.toString())
        };
    }

    /**
     * Generates the components for a generalized disjunctive ZKP branch.
     *
     * @param {bigint} x - Public part of ElGamal: x = g^r (mod p)
     * @param {bigint} y - Encrypted vote value: y = h^r * g^m (mod p)
     * @param {bigint} h - The election public key
     * @param {number} min - The minimum value of the range
     * @param {number} max - The maximum value of the range
     * @param {bigint} m - The actual message value between min and max
     * @param {number} increment - The incrementation to the array (no increment for single choice needed, but multiple choice has the zero message )
     */
    static generateDisjunctiveComponents(x, y, h, min, max, m, increment) {
        const P = CryptoConstants.P;
        const G = CryptoConstants.G;
        const Q = CryptoConstants.Q;

        const minBig = BigInt(min);
        const maxBig = BigInt(max);
        const rangeSize = Number(maxBig - minBig + 1n); //to account for the zero element before the [min,max] numbers

        const a = new Array(rangeSize + increment);
        const b = new Array(rangeSize + increment);
        const e = new Array(rangeSize + increment);
        const s = new Array(rangeSize + increment);

        let w = this.getSecureRandomBigInt(Q);
        let realIndex = m - minBig;

        for (let i = 0; i < rangeSize; i++) {
            const currentChoice = minBig + BigInt(i);

            if (BigInt(i) === realIndex) {
                a[i + increment] = this.Exp(G, w, P);
                b[i + increment] = this.Exp(h, w, P);
            } else {
                e[i + increment] = this.getSecureRandomBigInt(Q);
                s[i + increment] = this.getSecureRandomBigInt(Q);

                a[i + increment] = (this.Exp(G, s[i + increment], P) * this.Exp(x, Q - e[i + increment], P)) % P;

                const gToM = this.Exp(G, currentChoice, P);
                const invGToM = this.Exp(gToM, P - 2n, P);
                const yDividedByG = (y * invGToM) % P;

                b[i + increment] = (this.Exp(h, s[i + increment], P) * this.Exp(yDividedByG, Q - e[i + increment], P)) % P;
            }
        }

        return { w, a, b, e, s, realIndex };
    }

    /**
     * Proves that the total sum of messages across options equals exactly 1
     *
     * By multiplying all ciphertexts (x and y) of a question's choices together, it
     * aggregates the individual secret choices into a single unified ciphertext
     * It then creates a standard Chaum-Pedersen proof showing that the secret message
     * hidden inside this aggregated ciphertext is exactly equal to 1
     *
     * @param {bigint} electionId - that needs ot be serialized and pushed to the hash concatenation
     * @param {Array} encryptedOptions - Array of items containing {x, y, r}
     * @param {bigint} h - Public key
     * @param {bigint} K - The exponent for the aggregation (default is 1n but empty votes can proof to be 0 instead 1)
     */
    static generateOverallZkp(electionId, encryptedOptions, h, K = 1n) {
        const P = CryptoConstants.P;
        const G = CryptoConstants.G;
        const Q = CryptoConstants.Q;

        // 1. Aggregate X and Y and R
        let X = 1n;
        let Y = 1n;
        let R_total = 0n;

        for (const opt of encryptedOptions) {
            X = (X * BigInt(opt.x)) % P;
            Y = (Y * BigInt(opt.y)) % P;
            R_total = (R_total + BigInt(opt.r)) % Q;
        }

        //  Compute Commitments
        const w = this.getSecureRandomBigInt(Q);
        const A = this.Exp(G, w, P);
        const B = this.Exp(h, w, P);

        // Dynamically calculate Y / g^K
        const gmK = this.Exp(G, K, P);
        const invG = this.Exp(gmK, P - 2n, P); // modular inverse of g^K
        const Y_divided = (Y * invG) % P;

        //  Challenge overall_e_value
        const overall_e_value = this.hashToBigIntModQ(electionId, 'OVERALL', [G, h, X, Y_divided, A, B]);
        // Response overall_s_value
        const overall_s_value = (w + (overall_e_value * R_total)) % Q;
        return {
            overallEvalue: overall_e_value.toString(),
            overallSvalue: overall_s_value.toString(),
            x: X.toString(),
            y: Y.toString(),
            r: R_total.toString(),
        };
    }


    /**
     * Gives the proof of m0 = 0 ∨ mΣ = 0 to the backend to verify
     *
     * This will work similarly to a disjunctive proof, with the exception that one of two conditions
     * hold and not the basic interval inclusion.
     *
     * @param {bigint} electionId - that needs ot be serialized and pushed to the hash concatenation.
     * @param {bigint} alphaZero - x element of the Zero message (encrypted).
     * @param {bigint} betaZero - y element of the Zero message (encrypted).
     * @param {bigint} alphaSigma - x element of the Sum of message (encrypted).
     * @param {bigint} betaSigma - y element of the Sum of message (encrypted).
     * @param {bigint} h - Public Key.
     * @param {bigint} r - The randomness used in the ElGamal encryption.
     * @param {bigint} mZero - Acts as a boolean if the empty ballot was picked or not, needed for branching
     */
    static generateBlankProof(electionId, alphaZero, betaZero, alphaSigma, betaSigma, h, r, mZero) {
        const biElectionId = BigInt(electionId);
        const biAlphaZero = BigInt(alphaZero);
        const biBetaZero = BigInt(betaZero);
        const biAlphaSigma = BigInt(alphaSigma);
        const biBetaSigma = BigInt(betaSigma);
        const biH = BigInt(h);
        const biR = BigInt(r);
        const biMZero = BigInt(mZero);

        const P = CryptoConstants.P;
        const G = CryptoConstants.G;
        const Q = CryptoConstants.Q;

        let eSigma;
        let sSigma;
        let eZero;
        let sZero;
        const w = this.getSecureRandomBigInt(Q);

        if (biMZero === 0n) {
            eSigma = this.getSecureRandomBigInt(Q);
            sSigma = this.getSecureRandomBigInt(Q);

            const aSigma = (this.Exp(G, sSigma, P) * this.Exp(biAlphaSigma, Q - eSigma, P)) % P;
            const bSigma = (this.Exp(biH, sSigma, P) * this.Exp(biBetaSigma, Q - eSigma, P)) % P;

            const aZero = this.Exp(G, w, P);
            const bZero = this.Exp(biH, w, P);

            const hashComponents = [
                BigInt(G),
                biH,
                aZero,
                bZero,
                aSigma,
                bSigma
            ];

            const E = this.hashToBigIntModQ(biElectionId, 'BLANK_PROOF', hashComponents);

            eZero = (E - eSigma + Q) % Q;
            sZero = (w + (biR * eZero % Q) + Q) % Q;
        } else if (biMZero === 1n) {
            eZero = this.getSecureRandomBigInt(Q);
            sZero = this.getSecureRandomBigInt(Q);

            const aZero = (this.Exp(G, sZero, P) * this.Exp(biAlphaZero, Q - eZero, P)) % P;
            const bZero = (this.Exp(biH, sZero, P) * this.Exp(biBetaZero, Q - eZero, P)) % P;

            const aSigma = this.Exp(G, w, P);
            const bSigma = this.Exp(biH, w, P);

            const hashComponents = [
                BigInt(G),
                biH,
                aZero,
                bZero,
                aSigma,
                bSigma
            ];
            const E = this.hashToBigIntModQ(biElectionId, 'BLANK_PROOF', hashComponents);

            eSigma = (E - eZero + Q) % Q;
            sSigma = (w + (biR * eSigma % Q) + Q) % Q;
        }
        return {
            eZero: eZero.toString(),
            sZero: sZero.toString(),
            eSigma: eSigma.toString(),
            sSigma: sSigma.toString()
        };
    }

    /**
     * Generates a generalized disjunctive ZKP that 'm' is within the range [min, max] or that m0 = 1
     * This method proves to the verifier that the encrypted value 'm' is strictly a member
     * of the valid options set {min, min+1, ..., max} or that m0 = 1 without revealing which one it is.
     *
     * @params {bigint} electionId - Election data to be serialized and pushed to the hash
     * @params {bigint} m - The actual message value (must be between min and max)
     * @params {bigint} alphaZero - Public part of ElGamal for the zero message
     * @params {bigint} betaZero - Encrypted vote value part of ElGamal for the zero message
     * @params {bigint} x - Public part of ElGamal: x = g^r (mod p)
     * @params {bigint} y - Encrypted vote value part of ElGamal: y = h^r * g^m (mod p)
     * @params {bigint} r - The randomness used in the ElGamal encryption
     * @params {bigint} h - The election public key
     * @params {number} min - The minimum allowable value in the selection choice range
     * @params {number} max - The maximum allowable value in the selection choice range
     * @params {bigint} mZero - The message zero which can be either 0n (empty choice not picked) or 1n (empty choice picked)
     *
     * @returns {Object} An object containing arrays of challenges (e) and responses (s) as strings:
     * { e: ["e_min", ..., "e_max"], s: ["s_min", ..., "s_max"] }
     */
    static generateOverallProofEmptyBallot(electionId, m, alphaZero, betaZero, x, y, r, h, min, max, mZero) {
        const P = CryptoConstants.P;
        const G = CryptoConstants.G;
        const Q = CryptoConstants.Q;

        let eZero;
        let sZero;

        const hashComponents = [
            BigInt(G),
            BigInt(h)
        ];

        if (mZero === 0n) {
            eZero = this.getSecureRandomBigInt(Q);
            sZero = this.getSecureRandomBigInt(Q);

            const aZero = (this.Exp(G, sZero, P) * this.Exp(alphaZero, Q - eZero, P)) % P;

            const invG = this.Exp(G, P - 2n, P); // modular inverse of g
            const Y_divided = (betaZero * invG) % P;
            const bZero = (this.Exp(h, sZero, P) * this.Exp(Y_divided, Q - eZero, P)) % P;

            const { w, a, b, e, s, realIndex} = this.generateDisjunctiveComponents(x, y, h, min, max, m, 1);

            e[0] = eZero;
            s[0] = sZero;
            a[0] = aZero;
            b[0] = bZero;

            return this.createAllResponsesAndChallenges(hashComponents, aZero, bZero, electionId, e, s, realIndex + 1n, r, w, a, b);

        } else if (mZero === 1n) {
            const { w, a, b, e, s} = this.generateDisjunctiveComponents(x, y, h, min, max, m, 1);
            const aZero = CryptoUtils.Exp(G, w, P);
            const bZero = CryptoUtils.Exp(h, w, P);
            a[0] = aZero;
            b[0] = bZero;
            return this.createAllResponsesAndChallenges(hashComponents, aZero, bZero, electionId, e, s, 0n, r, w, a, b);
        }
    }

    /**
     * Calculates the hash from the given information and uses it to calculate the challenge and
     * response of the real challenge/response.
     *
     * @params {bigint[]} hashComponents - The hash components array to be populated
     * @params {bigint} aZero - The first commitment of message zero
     * @params {bigint} bZero - The second commitment of message zero
     * @params {bigint} electionId - The election id to be hashed
     * @params {bigint[]} e - The challenge array
     * @params {bigint[]} s - The response array
     * @params {bigint} realIndex - The real index of the actual message being picked
     * @params {bigint} r - The randomness from El Gamal
     * @params {bigint} w - The random exponent that was picked
     * @params {bigint[]} a - The array of first commitments so far
     * @params {bigint[]} b - The array of first commitments so far
     *
     * @returns {Object} An object containing arrays of challenges (e) and responses (s) as strings:
     * { e: ["e_min", ..., "e_max"], s: ["s_min", ..., "s_max"] }
     */
    static createAllResponsesAndChallenges(hashComponents, aZero, bZero, electionId, e, s, realIndex, r, w, a, b) {
        const Q = CryptoConstants.Q;
        const rangeSize = a.length;

        for (let i = 0; i < rangeSize; i++) {
            hashComponents.push(BigInt(a[i]));
            hashComponents.push(BigInt(b[i]));
        }

        const E = this.hashToBigIntModQ(electionId, 'OVERALL_PROOF_EMPTY_BALLOT', hashComponents);

        // e_real = E - sum(e_fake) mod Q
        const realIndexNumber = Number(realIndex);
        let sumFakeE = 0n;
        for (let i = 0; i < rangeSize; i++) {
            if (i !== realIndexNumber) {
                sumFakeE = (sumFakeE + e[i]) % Q;
            }
        }

        e[realIndexNumber] = (E - sumFakeE + Q) % Q;
        s[realIndexNumber] = ((w + (r * e[realIndexNumber])) % Q + Q) % Q;

        return {
            e: e.map(val => val.toString()),
            s: s.map(val => val.toString())
        };
    }
}
