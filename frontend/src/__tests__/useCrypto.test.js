import { describe, it, expect } from "vitest";
import { CryptoUtils } from "@/composables/useCrypto.js";

describe("CryptoUtils", () => {

    describe("getHashValue", () => {
        it("returns correct SHA-256 hex string", () => {
            const input = "Test this";
            const expected = "03f564177d6118d96b99d553074092b323c21a1662c1cf6b3490798e285a864a";
            expect(CryptoUtils.getHashValue(input)).toBe(expected);
        });
    });

    describe("Exp (Modular Exponentiation)", () => {
        it("calculates (base^exp) % mod correctly", () => {
            // 2^10 % 1000 = 1024 % 1000 = 24
            expect(CryptoUtils.Exp(2n, 10n, 1000n)).toBe(24n);
            // 5^3 % 13 = 125 % 13 = 8
            expect(CryptoUtils.Exp(5n, 3n, 13n)).toBe(8n);
        });

        it("handles base 1 and mod 1 cases", () => {
            expect(CryptoUtils.Exp(10n, 5n, 1n)).toBe(0n);
        });
    });

    describe("getSecureRandomBigInt", () => {
        it("returns a value within the range [0, q-1]", () => {
            const q = 100n;
            const val = CryptoUtils.getSecureRandomBigInt(q);
            expect(val).toBeGreaterThanOrEqual(0n);
            expect(val).toBeLessThan(q);
        });

        it("generates different values on consecutive calls", () => {
            const q = 1000000000000000000n;
            const val1 = CryptoUtils.getSecureRandomBigInt(q);
            const val2 = CryptoUtils.getSecureRandomBigInt(q);
            expect(val1).not.toBe(val2);
        });
    });
});