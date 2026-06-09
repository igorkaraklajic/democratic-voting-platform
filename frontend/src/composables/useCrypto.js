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
        while (exp > 0n) {
            if (exp % 2n === 1n) {
              res = (res * sqrs) % N;
              exp = exp - 1n
            }
            sqrs = (sqrs * sqrs) % N;
            exp = exp / 2n;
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
     * @param {string} domainLabel - Prevent replay attacks between different types of ZKPs
     * @param {Array<bigint|string>} items - The commitments and context to hash
     * @returns {bigint}
     */
    static hashToBigIntModQ(domainLabel, items) {
        const byteArrays = [];

        // Enforce Domain Separation (injecting the purpose of the hash first)
        byteArrays.push(new TextEncoder().encode(domainLabel));

        // convert every item to structured bytes
        for (const item of items) {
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

        // Concatenate all byte arrays natively
        const flatBytes = concatBytes(...byteArrays);

        // Hash via SHA-256
        const hashBytes = sha256(flatBytes);

        // Convert back to BigInt mod Q
        const hexString = bytesToHex(hashBytes);
        return BigInt('0x' + hexString) % CryptoConstants.Q;
    }




    /**
     * Generates disjunctive ZKP that m is 0 or 1
     * This method proves to the verifier (backend) that the encrypted ballot value 'm'
     * is strictly a member of the set {0, 1} without revealing which one it is.
     * It simulates a "fake" proof for the unchosen state and creates a "real" proof for
     * the actual choice, combining them using a Chaum-Pedersen style disjunctive challenge
     *
     * @params {bigint} m - The message (0n or 1n)
     * @params {bigint} x - public part of ElGamal x = g^r (mod p)
     * @params {bigint} y - encrypted votevalue part of ElGamal commitment y = h^r * g^m (mod p)
     * @params {bigint} r - The randomness used in encryption
     * @params {bigint} h - The election public key
     *
     * @returns {{
     * e0: string,
     * e1: string,
     * s0: string,
     * s1: string
     * }} The ZKP object containing challenges (e0, e1) and responses (s0, s1) as strings
     * to preserve BigInt precision during JSON serialization
     *
     */
    static generateDisjunctiveZkp(m, x, y, r, h) {
        const P = CryptoConstants.P;
        const G = CryptoConstants.G;
        const Q = CryptoConstants.Q;

        let e0, e1, s0, s1;
        let a0, b0, a1, b1;

        if (m === 0n) {
            // Real side is i=0, Fake side is j=1
            // Fake side (j=1)
            e1 = this.getSecureRandomBigInt(Q);
            s1 = this.getSecureRandomBigInt(Q);
            a1 = (this.Exp(G, s1, P) * this.Exp(x, Q - e1, P)) % P; // x^(-e1) is handled via group order Q - e1

            // y / g^1 calculation
            const invG1 = this.Exp(G, P - 2n, P); // Modular inverse of g^1
            const yDividedByG1 = (y * invG1) % P;
            b1 = (this.Exp(h, s1, P) * this.Exp(yDividedByG1, Q - e1, P)) % P;

            // Real side (i=0)
            const w = this.getSecureRandomBigInt(Q);
            a0 = this.Exp(G, w, P);
            b0 = this.Exp(h, w, P);

            // Master Challenge (real + fake)
            const E = this.hashToBigIntModQ('DISJUNCTIVE', [
                BigInt(G),
                BigInt(h),
                BigInt(x),
                BigInt(y),
                BigInt(a0),
                BigInt(b0),
                BigInt(a1),
                BigInt(b1)
            ]);

            //  Finalize Proof
            e0 = (E - e1 + Q) % Q;
            s0 = (w + r * e0) % Q;
        } else {
            // Real side is i=1, Fake side is j=0
            // Fake side (j=0)
            e0 = this.getSecureRandomBigInt(Q);
            s0 = this.getSecureRandomBigInt(Q);
            a0 = (this.Exp(G, s0, P) * this.Exp(x, Q - e0, P)) % P;
            b0 = (this.Exp(h, s0, P) * this.Exp(y, Q - e0, P)) % P; // M0 = 0, so y/g^0 = y

            //  Real side (i=1)
            const w = this.getSecureRandomBigInt(Q);
            a1 = this.Exp(G, w, P);
            b1 = this.Exp(h, w, P);

            // Master Challenge
            const E = this.hashToBigIntModQ('DISJUNCTIVE', [
                BigInt(G),
                BigInt(h),
                BigInt(x),
                BigInt(y),
                BigInt(a0),
                BigInt(b0),
                BigInt(a1),
                BigInt(b1)
            ]);
            //  Finalize Proof
            e1 = (E - e0 + Q) % Q;
            s1 = (w + r * e1) % Q;
        }

        return {
            e0: e0.toString(),
            e1: e1.toString(),
            s0: s0.toString(),
            s1: s1.toString()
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
     * @param {Array} encryptedOptions - Array of items containing {x, y, r}
     * @param {bigint} h - Public key
     * @param {bigint} K - The exponent for the aggregation (default is 1n but empty votes can proof to be 0 instead 1)
     */
    static generateOverallZkp(encryptedOptions, h, K = 1n) {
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
        const overall_e_value = this.hashToBigIntModQ('OVERALL', [G, h, X, Y_divided, A, B]);
        // Response overall_s_value
        const overall_s_value = (w + (overall_e_value * R_total)) % Q;
        return {
            overallEvalue: overall_e_value.toString(),
            overallSvalue: overall_s_value.toString(),
            x: X.toString(),
            y: Y.toString()
        };
    }
}
