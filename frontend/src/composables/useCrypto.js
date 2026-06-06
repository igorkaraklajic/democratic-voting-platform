import { sha256 } from 'https://esm.sh/@noble/hashes/sha2';
import { bytesToHex } from 'https://esm.sh/@noble/hashes/utils';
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
              exp = exp - 1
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
}
