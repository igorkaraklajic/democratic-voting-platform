import { sha256 } from '@noble/hashes/sha2.js';
import { CryptoConstants } from './CryptoConstants.js';
import { concatBytes, bytesToHex } from '@noble/hashes/utils.js';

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
        const P = CryptoConstants.P;
        const G = CryptoConstants.G;
        const Q = CryptoConstants.Q;

        const minBig = BigInt(min);
        const maxBig = BigInt(max);

        if (m < minBig || m > maxBig) {
            throw new Error("Message 'm' is out of the specified [min, max] range.");
        }

        const rangeSize = Number(maxBig - minBig + 1n);

        const a = new Array(rangeSize);
        const b = new Array(rangeSize);
        const e = new Array(rangeSize);
        const s = new Array(rangeSize);

        let w;
        let realIndex = Number(m - minBig);

        for (let i = 0; i < rangeSize; i++) {
            const currentChoice = minBig + BigInt(i);

            if (i === realIndex) {
                // real side
                w = this.getSecureRandomBigInt(Q);
                a[i] = this.Exp(G, w, P);
                b[i] = this.Exp(h, w, P);
            } else {
                // fake side
                e[i] = this.getSecureRandomBigInt(Q);
                s[i] = this.getSecureRandomBigInt(Q);

                // a_i = g^(s_i) * x^(-e_i) mod p
                a[i] = (this.Exp(G, s[i], P) * this.Exp(x, Q - e[i], P)) % P;

                const gToM = this.Exp(G, currentChoice, P);
                const invGToM = this.Exp(gToM, P - 2n, P); // modular inverse via Fermat's Little Theorem
                const yDividedByG = (y * invGToM) % P;

                // b_i = h^(s_i) * (y / g^currentChoice)^(-e_i) mod p
                b[i] = (this.Exp(h, s[i], P) * this.Exp(yDividedByG, Q - e[i], P)) % P;
            }
        }

        const hashComponents = [
            BigInt(G),
            BigInt(h),
            BigInt(x),
            BigInt(y)
        ];

        // Concat all individual commitments into the hash array to bind them to the challenge
        for (let i = 0; i < rangeSize; i++) {
            hashComponents.push(BigInt(a[i]));
            hashComponents.push(BigInt(b[i]));
        }

        const E = this.hashToBigIntModQ(electionId, 'DISJUNCTIVE', hashComponents);

        // e_real = E - sum(e_fake) mod Q
        let sumFakeE = 0n;
        for (let i = 0; i < rangeSize; i++) {
            if (i !== realIndex) {
                sumFakeE = (sumFakeE + e[i]) % Q;
            }
        }

        e[realIndex] = (E - sumFakeE + Q) % Q;
        s[realIndex] = (w + (r * e[realIndex])) % Q;

        return {
            e: e.map(val => val.toString()),
            s: s.map(val => val.toString())
        };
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
}
