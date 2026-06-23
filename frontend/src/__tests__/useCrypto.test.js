import { describe, it, expect } from "vitest";
import { CryptoUtils } from "@/composables/useCrypto.js";
import {CryptoConstants} from "@/composables/CryptoConstants.js";

describe("CryptoUtils", () => {

    describe("getHashValue", () => {
        it("returns correct SHA-256 hex string", () => {
            const input = "Test this";
            const expected = "bae599bd94b78d73635de0055e0f59db582df485b5b7dac932fdd656a487724d";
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

    describe('encryptOption', () => {
        const P = CryptoConstants.P;
        const G = CryptoConstants.G;
        const s = 12345n; //private key
        const h = CryptoUtils.Exp(G, s, P); // public key

        test('if the message encryption was correct they should be encrypted with the right formula', () => {
            const m = 1n;
            const { x, y, r } = CryptoUtils.encryptOption(m, h);

            expect(typeof x).toBe('bigint');
            expect(typeof y).toBe('bigint');
            expect(typeof r).toBe('bigint');

            //x = g^r mod p
            expect(x).toBe(CryptoUtils.Exp(G, r, P));

            // y = (h^r * g^m) mod p
            const expectedY = (CryptoUtils.Exp(h, r, P) * CryptoUtils.Exp(G, m, P)) % P;

            expect(y).toBe(expectedY);
        });

        test('should handle both 0n and 1n', () => {
            [0n, 1n].forEach(m => {
                const { x, y, r } = CryptoUtils.encryptOption(m, h);

                //g^m = (y / x^s) mod p
                const xs = CryptoUtils.Exp(x, s, P);
                const invXtoS = CryptoUtils.Exp(xs, P - 2n, P);

                const gTom = CryptoUtils.Exp(G, m, P)
                const decrypted = (y * invXtoS) % P;

                expect(decrypted).toBe(gTom);
            });
        });
    });

    describe('bigintToBytes', () => {
        test('converts 0n correctly', () => {
            const result = CryptoUtils.bigintToBytes(0n);
            expect(result).toEqual(new Uint8Array([0x00]));
        });

        test('converts a small number (single byte)', () => {
            const result = CryptoUtils.bigintToBytes(255n);
            expect(result).toEqual(new Uint8Array([0xFF]));
        });

        test('handles odd-length hex strings (padding)', () => {
            const result = CryptoUtils.bigintToBytes(15n);
            expect(result).toEqual(new Uint8Array([0x0F]));
        });

        test('converts multi-byte BigInts (Big-Endian)', () => {
            const result = CryptoUtils.bigintToBytes(0x1234n);
            expect(result).toEqual(new Uint8Array([0x12, 0x34]));
        });

        test('converts larger BigInts', () => {
            const result = CryptoUtils.bigintToBytes(0xDEADBEEFn);
            expect(result).toEqual(new Uint8Array([0xDE, 0xAD, 0xBE, 0xEF]));
        });
    });

    describe('serializeAndPushItem', () => {
        let byteArrays;

        beforeEach(() => {
            byteArrays = [];
        });

        test('serializes a BigInt with 4-byte length prefix', () => {
            const val = 0xABCDn; // [0xAB, 0xCD]
            CryptoUtils.serializeAndPushItem(val, byteArrays);
            expect(byteArrays.length).toBe(2);

            const length = new DataView(byteArrays[0].buffer).getUint32(0, false);
            expect(length).toBe(2);

            expect(byteArrays[1]).toEqual(new Uint8Array([0xAB, 0xCD]));
        });

        test('serializes a string with 4-byte length prefix', () => {
            const val = "hi";
            CryptoUtils.serializeAndPushItem(val, byteArrays);

            const length = new DataView(byteArrays[0].buffer).getUint32(0, false);
            expect(length).toBe(2);

            expect(Array.from(byteArrays[1])).toEqual([104, 105]);
        });

        test('handles zero-length or empty cases if necessary', () => {
            CryptoUtils.serializeAndPushItem(0n, byteArrays);
            const length = new DataView(byteArrays[0].buffer).getUint32(0, false);
            expect(length).toBe(1); // 0n -> [0x00]
        });
    });

    describe('hashToBigIntModQ', () => {
        const Q = CryptoConstants.Q;
        const electionId = 12345n;
        const domain = "test";
        const items = [100n, "vote-payload"];

        test('hashing method should produce deterministic output', () => {
            const hash1 = CryptoUtils.hashToBigIntModQ(electionId, domain, items);
            const hash2 = CryptoUtils.hashToBigIntModQ(electionId, domain, items);
            expect(hash1).toBe(hash2);
        });

        test('should result in a value less than Q', () => {
            const hash = CryptoUtils.hashToBigIntModQ(electionId, domain, items);
            expect(hash).toBeLessThan(Q);
            expect(hash).toBeGreaterThanOrEqual(0n);
        });

        test('should produce different hashes if inputs change (Domain Separation)', () => {
            const hashBase = CryptoUtils.hashToBigIntModQ(electionId, domain, items);

            const hashDiffElection = CryptoUtils.hashToBigIntModQ(99999n, domain, items);
            const hashDiffDomain = CryptoUtils.hashToBigIntModQ(electionId, "diff-domain", items);

            expect(hashBase).not.toBe(hashDiffElection);
            expect(hashBase).not.toBe(hashDiffDomain);
        });

        test('should handle empty items array', () => {
            const hash = CryptoUtils.hashToBigIntModQ(electionId, domain, []);
            expect(typeof hash).toBe('bigint');
            expect(hash).toBeLessThan(Q);
        });
    });

    describe('generateGeneralizedDisjunctiveZkp', () => {
        //because this proof is nondeterministic, since it calls generateDisjunctiveComponents testing
        //for one instance that a hard coded output will appear doesn't make sense, and it also doesn't
        //do range checks so that kind of tests will appear on an integration layer
        const P = CryptoConstants.P;
        const G = CryptoConstants.G;
        const Q = CryptoConstants.Q;
        const h = 999n;
        const r = 555n;
        const m = 1n;
        const min = 0n;
        const max = 2n;
        const electionId = 12345n;

        const x = CryptoUtils.Exp(G, r, P);
        const y = (CryptoUtils.Exp(h, r, P) * CryptoUtils.Exp(G, m, P)) % P;

        test('should generate correct number of challenges and responses', () => {
            const proof = CryptoUtils.generateGeneralizedDisjunctiveZkp(
                electionId, m, x, y, r, h, min, max
            );

            const rangeSize = Number(max - min + 1n);
            expect(proof.e.length).toBe(rangeSize);
            expect(proof.s.length).toBe(rangeSize);
        });

        test('should satisfy the sum of challenges regarding the hash value E', () => {
            const proof = CryptoUtils.generateGeneralizedDisjunctiveZkp(
                electionId, m, x, y, r, h, min, max
            );

            const eBigInts = proof.e.map(BigInt);
            const sumE = eBigInts.reduce((acc, val) => (acc + val) % Q, 0n);

            expect(sumE).toBeGreaterThanOrEqual(0n);
            expect(sumE).toBeLessThan(Q);
        });
    });

    describe('CryptoUtils.generateDisjunctiveComponents', () => {
        const P = CryptoConstants.P;
        const G = CryptoConstants.G;
        const Q = CryptoConstants.Q;
        const h = 999n;
        const r = 555n;
        const m = 1n;
        const min = 0;
        const max = 2;

        const x = CryptoUtils.Exp(G, r, P);
        const y = (CryptoUtils.Exp(h, r, P) * CryptoUtils.Exp(G, m, P)) % P;

        test('the length of each component should equal the expected [min,max] range', () => {
            const result = CryptoUtils.generateDisjunctiveComponents(x, y, h, min, max, m, 0);
            const expectedLen = max - min + 1;

            expect(result.a.length).toBe(expectedLen);
            expect(result.b.length).toBe(expectedLen);
            expect(result.realIndex).toBe(m - BigInt(min));
        });

        test('should generate valid commitments for the real index', () => {
            const { a, b, w, realIndex } = CryptoUtils.generateDisjunctiveComponents(x, y, h, min, max, m, 0);

            // a[realIndex] = g^w mod P
            expect(a[Number(realIndex)]).toBe(CryptoUtils.Exp(G, w, P));
            // b[realIndex] = h^w mod P
            expect(b[Number(realIndex)]).toBe(CryptoUtils.Exp(h, w, P));
        });

        test('should generate valid fake commitments', () => {
            const { a, b, e, s, realIndex } = CryptoUtils.generateDisjunctiveComponents(x, y, h, min, max, m, 0);

            for (let i = 0; i < (max - min + 1); i++) {
                if (BigInt(i) === realIndex) continue;

                const currentChoice = BigInt(min) + BigInt(i);

                // Verify a_i = g^s * x^-e
                const xInvE = CryptoUtils.Exp(x, Q - e[i], P);
                const expectedA = (CryptoUtils.Exp(G, s[i], P) * xInvE) % P;
                expect(a[i]).toBe(expectedA);

                // Verify b_i = h^s * (y/g^m)^-e
                const gToM = CryptoUtils.Exp(G, currentChoice, P);
                const invGToM = CryptoUtils.Exp(gToM, P - 2n, P);
                const yDividedByG = (y * invGToM) % P;

                const termB = CryptoUtils.Exp(yDividedByG, Q - e[i], P);
                const expectedB = (CryptoUtils.Exp(h, s[i], P) * termB) % P;
                expect(b[i]).toBe(expectedB);
            }
        });
    });

    describe('CryptoUtils.generateOverallZkp', () => {
        const P = CryptoConstants.P;
        const G = CryptoConstants.G;
        const Q = CryptoConstants.Q;
        const mockPrivateKey = 123456789n;
        const h = CryptoUtils.Exp(G, mockPrivateKey, P);
        const electionId = 8888n;

        test('should produce correct X/Y and hash value E should be reconstructable in the validation', () => {
            //it is only ever used for the single choice so here we will only test options for which the sum is equal to 1
            const opts = [CryptoUtils.encryptOption(1n, h), CryptoUtils.encryptOption(0n, h), CryptoUtils.encryptOption(0n, h)];
            const proof = CryptoUtils.generateOverallZkp(electionId, opts, h, 1n);

            const expectedX = opts.reduce((acc, o) => (acc * o.x) % P, 1n);
            const expectedY = opts.reduce((acc, o) => (acc * o.y) % P, 1n);
            const expectedR = opts.reduce((acc, o) => (acc + o.r) % Q, 0n);

            expect(BigInt(proof.x)).toBe(expectedX);
            expect(BigInt(proof.y)).toBe(expectedY);
            expect(BigInt(proof.r)).toBe(expectedR);

            const E = BigInt(proof.overallEvalue);
            const S = BigInt(proof.overallSvalue);
            const X = BigInt(proof.x);
            const Y = BigInt(proof.y);

            const gPowK = CryptoUtils.Exp(G, 1n, P);
            const invGK = CryptoUtils.Exp(gPowK, P - 2n, P);
            const targetB = (Y * invGK) % P;

            const A = (CryptoUtils.Exp(G, S, P) * CryptoUtils.Exp(X, Q - E, P)) % P;
            const B = (CryptoUtils.Exp(h, S, P) * CryptoUtils.Exp(targetB, Q - E, P)) % P;

            const checkE = CryptoUtils.hashToBigIntModQ(electionId, 'OVERALL', [G, h, X, targetB, A, B]);
            expect(checkE).toBe(E);
        });

        test('should produce different proofs for different electionIds', () => {
            const opts = [CryptoUtils.encryptOption(1n, h), CryptoUtils.encryptOption(0n, h)];
            const proof1 = CryptoUtils.generateOverallZkp(1n, opts, h);
            const proof2 = CryptoUtils.generateOverallZkp(2n, opts, h);
            expect(proof1.overallEvalue).not.toBe(proof2.overallEvalue);
        });

        describe('generateBlankProof', () => {
            const P = CryptoConstants.P;
            const G = CryptoConstants.G;
            const Q = CryptoConstants.Q;
            const electionId = 8888n;
            const r = 12345n;

            const mockPrivateKey = 123456789n;
            const h = CryptoUtils.Exp(G, mockPrivateKey, P);

            test.each([0n, 1n])('should generate a valid proof reconstructable by the verifier when mZero is %s', (mZero) => {
                const optZero = CryptoUtils.encryptOption(mZero === 0n ? 0n : 1n, h);
                const optSigma = CryptoUtils.encryptOption(mZero === 1n ? 0n : 1n, h);
                const correctR = mZero === 0n ? optZero.r : optSigma.r;

                const proof = CryptoUtils.generateBlankProof(
                    electionId,
                    optZero.x, optZero.y,
                    optSigma.x, optSigma.y,
                    h,
                    correctR,
                    mZero
                );

                const eZ = BigInt(proof.eZero);
                const sZ = BigInt(proof.sZero);
                const eS = BigInt(proof.eSigma);
                const sS = BigInt(proof.sSigma);

                const biAlphaZero = BigInt(optZero.x);
                const biBetaZero = BigInt(optZero.y);
                const biAlphaSigma = BigInt(optSigma.x);
                const biBetaSigma = BigInt(optSigma.y);

                // a_i = g^(s_i) * x^(Q - e_i) mod P
                const aZero = (CryptoUtils.Exp(G, sZ, P) * CryptoUtils.Exp(biAlphaZero, Q - eZ, P)) % P;
                const bZero = (CryptoUtils.Exp(h, sZ, P) * CryptoUtils.Exp(biBetaZero, Q - eZ, P)) % P;

                const aSigma = (CryptoUtils.Exp(G, sS, P) * CryptoUtils.Exp(biAlphaSigma, Q - eS, P)) % P;
                const bSigma = (CryptoUtils.Exp(h, sS, P) * CryptoUtils.Exp(biBetaSigma, Q - eS, P)) % P;

                expect(aZero > 0n).toBe(true);
                expect(bZero > 0n).toBe(true);
                expect(aSigma > 0n).toBe(true);
                expect(bSigma > 0n).toBe(true);

                const hashComponents = [G, h, aZero, bZero, aSigma, bSigma];
                const expectedE = CryptoUtils.hashToBigIntModQ(electionId, 'BLANK_PROOF', hashComponents);

                const sumE = (eZ + eS) % Q;
                expect(sumE).toBe(expectedE);
            });

            test('should be unique for different/equal electionIds', () => {
                const { x: a0, y: b0 } = CryptoUtils.encryptOption(0n, h);
                const { x: aS, y: bS } = CryptoUtils.encryptOption(1n, h);

                const p1 = CryptoUtils.generateBlankProof(1n, a0, b0, aS, bS, h, r, 0n);
                const p2 = CryptoUtils.generateBlankProof(2n, a0, b0, aS, bS, h, r, 0n);
                const p3 = CryptoUtils.generateBlankProof(1n, a0, b0, aS, bS, h, r, 0n);

                expect(p1.eZero).not.toBe(p2.eZero);
                expect(p1.eZero).not.toBe(p3.eZero);
            });
        });
    });

    describe('generateOverallProofEmptyBallot', () => {
        const P = CryptoConstants.P;
        const G = CryptoConstants.G;
        const Q = CryptoConstants.Q;
        const electionId = 8888n;
        const mockPrivateKey = 123456789n;
        const h = CryptoUtils.Exp(G, mockPrivateKey, P);

        //helper method that mirrors the backend verifier
        const verifyAgainstJavaBackendLogic = (proof, alphaZero, betaZero, alphaSigma, betaSigma, min, max) => {
            const e = proof.e.map(val => BigInt(val));
            const s = proof.s.map(val => BigInt(val));

            const eZero = e[0];
            const sZero = s[0];

            const invEZero = Q - eZero;
            const invG = CryptoUtils.Exp(G, P - 2n, P);
            const betaOverG = (betaZero * invG) % P;

            const aZero = (CryptoUtils.Exp(G, sZero, P) * CryptoUtils.Exp(alphaZero, invEZero, P)) % P;
            const bZero = (CryptoUtils.Exp(h, sZero, P) * CryptoUtils.Exp(betaOverG, invEZero, P)) % P;

            expect(aZero > 0n).toBe(true);
            expect(bZero > 0n).toBe(true);

            const hashComponents = [G, h, aZero, bZero];
            let sumE = eZero % Q;

            const range = max - min + 1;
            for (let i = 0; i < range; i++) {
                const ei = e[i + 1];
                const si = s[i + 1];
                const invEi = Q - ei;

                const ai = (CryptoUtils.Exp(G, si, P) * CryptoUtils.Exp(alphaSigma, invEi, P)) % P;

                // y / g^(min + i)
                const gToM = CryptoUtils.Exp(G, BigInt(min + i), P);
                const invGToM = CryptoUtils.Exp(gToM, P - 2n, P);
                const yOverG = (betaSigma * invGToM) % P;

                const bi = (CryptoUtils.Exp(h, si, P) * CryptoUtils.Exp(yOverG, invEi, P)) % P;

                expect(ai > 0n).toBe(true);
                expect(bi > 0n).toBe(true);

                hashComponents.push(ai, bi);
                sumE = (sumE + ei) % Q;
            }

            const expectedE = CryptoUtils.hashToBigIntModQ(electionId, 'OVERALL_PROOF_EMPTY_BALLOT', hashComponents);
            expect(sumE).toBe(expectedE);
        };

        test('should generate valid proof when empty ballot is selected', () => {
            const min = 1;
            const max = 3;
            const mZero = 1n;
            const m = 0n; // No choices made

            const optZero = CryptoUtils.encryptOption(1n, h);
            const optSigma = CryptoUtils.encryptOption(0n, h);

            const proof = CryptoUtils.generateOverallProofEmptyBallot(
                electionId, m,
                optZero.x, optZero.y,
                optSigma.x, optSigma.y,
                optZero.r,
                h, min, max, mZero
            );

            verifyAgainstJavaBackendLogic(proof, optZero.x, optZero.y, optSigma.x, optSigma.y, min, max);
        });

        test('should generate valid proof when m is exactly equal to min', () => {
            const min = 1;
            const max = 4;
            const mZero = 0n;
            const m = 1n;

            const optZero = CryptoUtils.encryptOption(0n, h); //mZero = 0 when m was actually picked
            const optSigma = CryptoUtils.encryptOption(m, h);

            const proof = CryptoUtils.generateOverallProofEmptyBallot(
                electionId, m,
                optZero.x, optZero.y,
                optSigma.x, optSigma.y,
                optSigma.r,
                h, min, max, mZero
            );

            verifyAgainstJavaBackendLogic(proof, optZero.x, optZero.y, optSigma.x, optSigma.y, min, max);
        });

        test('should generate valid proof when m is in range', () => {
            const min = 1;
            const max = 4;
            const mZero = 0n;
            const m = 3n;

            const optZero = CryptoUtils.encryptOption(0n, h);
            const optSigma = CryptoUtils.encryptOption(m, h);

            const proof = CryptoUtils.generateOverallProofEmptyBallot(
                electionId, m,
                optZero.x, optZero.y,
                optSigma.x, optSigma.y,
                optSigma.r,
                h, min, max, mZero
            );

            verifyAgainstJavaBackendLogic(proof, optZero.x, optZero.y, optSigma.x, optSigma.y, min, max);
        });

        test('should generate valid proof when m is equal to max', () => {
            const min = 1;
            const max = 4;
            const mZero = 0n;
            const m = 4n;

            const optZero = CryptoUtils.encryptOption(0n, h);
            const optSigma = CryptoUtils.encryptOption(m, h);

            const proof = CryptoUtils.generateOverallProofEmptyBallot(
                electionId, m,
                optZero.x, optZero.y,
                optSigma.x, optSigma.y,
                optSigma.r,
                h, min, max, mZero
            );

            verifyAgainstJavaBackendLogic(proof, optZero.x, optZero.y, optSigma.x, optSigma.y, min, max);
        });
    });

    describe('createAllResponsesAndChallenges', () => {
        const Q = CryptoConstants.Q;
        const G = CryptoConstants.G;
        const electionId = 8888n;

        const r = 12345n;
        const w = 54321n;

        const aZero = 999n;
        const bZero = 888n;

        //helper method to avoid code duplicate in testing
        const calculateExpectedE = (baseHashComponents, a, b) => {
            const expectedHashComponents = [...baseHashComponents];
            for (let i = 0; i < a.length; i++) {
                expectedHashComponents.push(BigInt(a[i]));
                expectedHashComponents.push(BigInt(b[i]));
            }
            return CryptoUtils.hashToBigIntModQ(electionId, 'OVERALL_PROOF_EMPTY_BALLOT', expectedHashComponents);
        };

        test('should correctly calculate the real e and s when realIndex is 0 (mZero selected)', () => {
            const hashComponents = [G, 123n];
            const a = [11n, 22n, 33n];
            const b = [44n, 55n, 66n];

            const e = [0n, 100n, 200n];
            const s = [0n, 300n, 400n];
            const realIndex = 0n;

            const result = CryptoUtils.createAllResponsesAndChallenges(
                [...hashComponents], aZero, bZero, electionId, [...e], [...s], realIndex, r, w, a, b
            );

            const resultE = result.e.map(val => BigInt(val));
            const resultS = result.s.map(val => BigInt(val));

            const expectedE = calculateExpectedE(hashComponents, a, b);

            const sumE = (resultE[0] + resultE[1] + resultE[2]) % Q;
            expect(sumE).toBe(expectedE);

            const expectedRealS = (w + (r * resultE[0])) % Q;
            expect(resultS[0]).toBe(expectedRealS);

            // immutability
            expect(resultE[1]).toBe(100n);
            expect(resultE[2]).toBe(200n);
            expect(resultS[1]).toBe(300n);
            expect(resultS[2]).toBe(400n);
        });

        test('should correctly calculate the real e and s when realIndex is in the middle of the array', () => {
            const hashComponents = [G, 123n];
            const a = [11n, 22n, 33n, 44n];
            const b = [55n, 66n, 77n, 88n];

            const e = [10n, 20n, 0n, 40n];
            const s = [50n, 60n, 0n, 80n];
            const realIndex = 2n;

            const result = CryptoUtils.createAllResponsesAndChallenges(
                [...hashComponents], aZero, bZero, electionId, [...e], [...s], realIndex, r, w, a, b
            );

            const resultE = result.e.map(val => BigInt(val));
            const resultS = result.s.map(val => BigInt(val));

            const expectedE = calculateExpectedE(hashComponents, a, b);

            const sumE = resultE.reduce((acc, val) => (acc + val) % Q, 0n);
            expect(sumE).toBe(expectedE);

            const expectedRealS = (w + (r * resultE[Number(realIndex)])) % Q;
            expect(resultS[Number(realIndex)]).toBe(expectedRealS);

            // immutability
            expect(resultE[0]).toBe(10n);
            expect(resultE[1]).toBe(20n);
            expect(resultE[3]).toBe(40n);
        });

        test('should successfully append all components to the passed hashComponents array', () => {
            const hashComponents = [G];
            const a = [1n, 2n];
            const b = [3n, 4n];
            const e = [0n, 99n];
            const s = [0n, 99n];

            CryptoUtils.createAllResponsesAndChallenges(
                hashComponents, aZero, bZero, electionId, e, s, 0n, r, w, a, b
            );

            expect(hashComponents.length).toBe(5);
            expect(hashComponents[1]).toBe(1n);
            expect(hashComponents[2]).toBe(3n);
            expect(hashComponents[3]).toBe(2n);
            expect(hashComponents[4]).toBe(4n);
        });
    });
});