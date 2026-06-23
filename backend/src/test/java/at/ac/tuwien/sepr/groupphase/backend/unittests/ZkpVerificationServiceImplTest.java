package at.ac.tuwien.sepr.groupphase.backend.unittests;

import at.ac.tuwien.sepr.groupphase.backend.config.CryptoConstants;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.BlankProofDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.DisjunctiveZkpDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.OverallZkpDto;
import at.ac.tuwien.sepr.groupphase.backend.service.impl.ZkpVerificationServiceImpl;
import org.bouncycastle.crypto.digests.SHA256Digest;
import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ZkpVerificationServiceImplTest {

    private final BigInteger valP = CryptoConstants.valP;
    private final BigInteger valQ = CryptoConstants.valQ;
    private final BigInteger valG = CryptoConstants.valG;

    private final BigInteger electionId = new BigInteger("8888");
    private final BigInteger s = new BigInteger("123456");
    private final BigInteger h = valG.modPow(s, valP);

    private final ZkpVerificationServiceImpl verifierService =new ZkpVerificationServiceImpl();

    // encrypted zero / sigma messages
    private BigInteger alphaZ;
    private BigInteger betaZ;
    private BigInteger alphaS;
    private BigInteger betaS;

    // A simple container class to hold the generated components
    static class ZkpComponents {
        BigInteger w;
        BigInteger[] a, b, e, s;
        int realIndex;
    }

    // Mimics frontend: static generateDisjunctiveComponents
    private ZkpComponents generateDisjunctiveComponents(BigInteger x, BigInteger y, BigInteger h, int min, int max, int m, int increment) {
        int rangeSize = max - min + 1;
        ZkpComponents comps = new ZkpComponents();

        comps.a = new BigInteger[rangeSize + increment];
        comps.b = new BigInteger[rangeSize + increment];
        comps.e = new BigInteger[rangeSize + increment];
        comps.s = new BigInteger[rangeSize + increment];

        comps.w = new BigInteger("67");
        comps.realIndex = m - min;

        for (int i = 0; i < rangeSize; i++) {
            BigInteger currentChoice = BigInteger.valueOf(min + i);
            int idx = i + increment;

            if (i == comps.realIndex) {
                comps.a[idx] = valG.modPow(comps.w, valP);
                comps.b[idx] = h.modPow(comps.w, valP);
            } else {
                comps.e[idx] = BigInteger.valueOf((i + 1) * 36L).mod(valQ);
                comps.s[idx] = BigInteger.valueOf((i + 1) * 56L).mod(valQ);

                BigInteger invFakeE = valQ.subtract(comps.e[idx]);

                // a_i = g^s_i * x^(Q - e_i) mod P
                comps.a[idx] = valG.modPow(comps.s[idx], valP)
                                   .multiply(x.modPow(invFakeE, valP)).mod(valP);

                // y / g^choice
                BigInteger gToM = valG.modPow(currentChoice, valP);
                BigInteger invGToM = gToM.modInverse(valP);
                BigInteger yDividedByG = y.multiply(invGToM).mod(valP);

                // b_i = h^s_i * (y / g^choice)^(Q - e_i) mod P
                comps.b[idx] = h.modPow(comps.s[idx], valP)
                                .multiply(yDividedByG.modPow(invFakeE, valP)).mod(valP);
            }
        }
        return comps;
    }


    //Mimics frontend: static generateGeneralizedDisjunctiveZkp
    private ProofPayload generateGeneralizedDisjunctiveZkp(int m, BigInteger r, BigInteger h, int min, int max) {
        BigInteger x = valG.modPow(r, valP);
        BigInteger gToM = valG.modPow(BigInteger.valueOf(m), valP);
        BigInteger y = h.modPow(r, valP).multiply(gToM).mod(valP);

        ZkpComponents comps = generateDisjunctiveComponents(x, y, h, min, max, m, 0);

        List<BigInteger> hashComponents = new ArrayList<>(List.of(valG, h, x, y));
        for (int i = 0; i < comps.a.length; i++) {
            hashComponents.add(comps.a[i]);
            hashComponents.add(comps.b[i]);
        }

        BigInteger E = verifierService.hashToBigIntModQ(electionId, "DISJUNCTIVE", hashComponents);

        // e_real = E - sum(e_fake) mod Q
        BigInteger sumFakeE = BigInteger.ZERO;
        for (int i = 0; i < comps.e.length; i++) {
            if (i != comps.realIndex) {
                sumFakeE = sumFakeE.add(comps.e[i]).mod(valQ);
            }
        }

        BigInteger realE = E.subtract(sumFakeE).mod(valQ);
        if (realE.compareTo(BigInteger.ZERO) < 0) {
            realE = realE.add(valQ);
        }

        // s_real = w + r * e_real mod Q
        BigInteger realS = comps.w.add(r.multiply(realE)).mod(valQ);

        comps.e[comps.realIndex] = realE;
        comps.s[comps.realIndex] = realS;

        String[] eStr = new String[comps.e.length];
        String[] sStr = new String[comps.s.length];
        for (int i = 0; i < comps.e.length; i++) {
            eStr[i] = comps.e[i].toString();
            sStr[i] = comps.s[i].toString();
        }

        DisjunctiveZkpDto zkpDto = new DisjunctiveZkpDto(eStr, sStr);
        return new ProofPayload(x.toString(), y.toString(), zkpDto);
    }

    record ProofPayload(String x, String y, DisjunctiveZkpDto zkp) {}

    //mimic the frontend method generateOverallZkp
    //method used only for single choice so 1 will be used where K is expected
    private OverallZkpDto generateOverallZkp(long valK, BigInteger rTotal) {
        BigInteger x = valG.modPow(rTotal, valP);
        BigInteger gToK = valG.modPow(BigInteger.valueOf(valK), valP);
        BigInteger y = h.modPow(rTotal, valP).multiply(gToK).mod(valP);

        BigInteger w = new BigInteger("87677"); //simulating randomness to avoid unnecessary overhead

        BigInteger a = valG.modPow(w, valP);
        BigInteger b = h.modPow(w, valP);

        BigInteger invGToK = gToK.modInverse(valP);
        BigInteger yDivided = y.multiply(invGToK).mod(valP);

        List<BigInteger> hashComponents = List.of(valG, h, x, yDivided, a, b);
        BigInteger e = verifierService.hashToBigIntModQ(electionId, "OVERALL", hashComponents);

        BigInteger s = w.add(e.multiply(rTotal)).mod(valQ);

        return new OverallZkpDto(
            new String[]{e.toString()},
            new String[]{s.toString()},
            x.toString(),
            y.toString()
        );
    }

    //mimics the frontend generateBlankProof
    private BlankProofDto generateValidBlankProof(int mZero, BigInteger alphaZero, BigInteger betaZero,
                                                  BigInteger alphaSigma, BigInteger betaSigma, BigInteger r) {
        BigInteger eZero, sZero, eSigma, sSigma;
        BigInteger w = new BigInteger("7414141").mod(valQ);

        if (mZero == 0) {
            eSigma = new BigInteger("1242143").mod(valQ);
            sSigma = new BigInteger("5125215").mod(valQ);

            BigInteger invEsigma = valQ.subtract(eSigma);
            BigInteger aSigma = valG.modPow(sSigma, valP).multiply(alphaSigma.modPow(invEsigma, valP)).mod(valP);
            BigInteger bSigma = h.modPow(sSigma, valP).multiply(betaSigma.modPow(invEsigma, valP)).mod(valP);

            BigInteger aZero = valG.modPow(w, valP);
            BigInteger bZero = h.modPow(w, valP);

            List<BigInteger> hashComponents = List.of(valG, h, aZero, bZero, aSigma, bSigma);
            BigInteger E = verifierService.hashToBigIntModQ(electionId, "BLANK_PROOF", hashComponents);

            eZero = E.subtract(eSigma).mod(valQ);
            if (eZero.compareTo(BigInteger.ZERO) < 0) eZero = eZero.add(valQ);
            sZero = w.add(r.multiply(eZero)).mod(valQ);
        } else {
            eZero = new BigInteger("123512533").mod(valQ);
            sZero = new BigInteger("512351251").mod(valQ);

            BigInteger invEzero = valQ.subtract(eZero);
            BigInteger aZero = valG.modPow(sZero, valP).multiply(alphaZero.modPow(invEzero, valP)).mod(valP);
            BigInteger bZero = h.modPow(sZero, valP).multiply(betaZero.modPow(invEzero, valP)).mod(valP);

            BigInteger aSigma = valG.modPow(w, valP);
            BigInteger bSigma = h.modPow(w, valP);

            List<BigInteger> hashComponents = List.of(valG, h, aZero, bZero, aSigma, bSigma);
            BigInteger E = verifierService.hashToBigIntModQ(electionId, "BLANK_PROOF", hashComponents);

            eSigma = E.subtract(eZero).mod(valQ);
            if (eSigma.compareTo(BigInteger.ZERO) < 0) eSigma = eSigma.add(valQ);
            sSigma = w.add(r.multiply(eSigma)).mod(valQ);
        }

        return new BlankProofDto(
            eZero.toString(), sZero.toString(),
            eSigma.toString(), sSigma.toString(),
            alphaZero.toString(), betaZero.toString(),
            alphaSigma.toString(), betaSigma.toString()
        );
    }

    //Mimics frontend generateOverallProofEmptyBallot
    private OverallZkpDto generateValidOverallEmptyBallotProof(int m, int mZero, BigInteger r, int min, int max, BlankProofDto zkpBp) {
        int rangeSize = max - min + 1;

        BigInteger[] a = new BigInteger[rangeSize + 1];
        BigInteger[] b = new BigInteger[rangeSize + 1];
        BigInteger[] e = new BigInteger[rangeSize + 1];
        BigInteger[] s = new BigInteger[rangeSize + 1];

        BigInteger w = new BigInteger("124512547").mod(valQ);
        int realIndex;

        BigInteger alphaZero = new BigInteger(zkpBp.alphaZero());
        BigInteger betaZero = new BigInteger(zkpBp.betaZero());
        BigInteger alphaSigma = new BigInteger(zkpBp.alphaSigma());
        BigInteger betaSigma = new BigInteger(zkpBp.betaSigma());

        if (mZero == 0) {
            realIndex = (m - min) + 1;

            e[0] = new BigInteger("3").mod(valQ);
            s[0] = new BigInteger("5").mod(valQ);

            BigInteger invE0 = valQ.subtract(e[0]);
            a[0] = valG.modPow(s[0], valP).multiply(alphaZero.modPow(invE0, valP)).mod(valP);

            BigInteger invG = valG.modInverse(valP);
            BigInteger yDivided = betaZero.multiply(invG).mod(valP);
            b[0] = h.modPow(s[0], valP).multiply(yDivided.modPow(invE0, valP)).mod(valP);

            for (int i = 0; i < rangeSize; i++) {
                int idx = i + 1;
                BigInteger currentChoice = BigInteger.valueOf(min + i);

                if (idx == realIndex) {
                    a[idx] = valG.modPow(w, valP);
                    b[idx] = h.modPow(w, valP);
                } else {
                    e[idx] = BigInteger.valueOf((i + 1) * 7L).mod(valQ);
                    s[idx] = BigInteger.valueOf((i + 1) * 11L).mod(valQ);

                    BigInteger invEi = valQ.subtract(e[idx]);
                    a[idx] = valG.modPow(s[idx], valP).multiply(alphaSigma.modPow(invEi, valP)).mod(valP);

                    BigInteger gToM = valG.modPow(currentChoice, valP);
                    BigInteger yOverG = betaSigma.multiply(gToM.modInverse(valP)).mod(valP);
                    b[idx] = h.modPow(s[idx], valP).multiply(yOverG.modPow(invEi, valP)).mod(valP);
                }
            }
        } else {
            realIndex = 0;

            a[0] = valG.modPow(w, valP);
            b[0] = h.modPow(w, valP);

            for (int i = 0; i < rangeSize; i++) {
                int idx = i + 1;
                BigInteger currentChoice = BigInteger.valueOf(min + i);

                e[idx] = BigInteger.valueOf((i + 1) * 7L).mod(valQ);
                s[idx] = BigInteger.valueOf((i + 1) * 11L).mod(valQ);

                BigInteger invEi = valQ.subtract(e[idx]);
                a[idx] = valG.modPow(s[idx], valP).multiply(alphaSigma.modPow(invEi, valP)).mod(valP);

                BigInteger gToM = valG.modPow(currentChoice, valP);
                BigInteger yOverG = betaSigma.multiply(gToM.modInverse(valP)).mod(valP);
                b[idx] = h.modPow(s[idx], valP).multiply(yOverG.modPow(invEi, valP)).mod(valP);
            }
        }

        List<BigInteger> hashComponents = new ArrayList<>(List.of(valG, h));
        for (int i = 0; i <= rangeSize; i++) {
            hashComponents.add(a[i]);
            hashComponents.add(b[i]);
        }
        BigInteger E = verifierService.hashToBigIntModQ(electionId, "OVERALL_PROOF_EMPTY_BALLOT", hashComponents);

        BigInteger sumFakeE = BigInteger.ZERO;
        for (int i = 0; i <= rangeSize; i++) {
            if (i != realIndex) {
                sumFakeE = sumFakeE.add(e[i]).mod(valQ);
            }
        }

        BigInteger realE = E.subtract(sumFakeE).mod(valQ);
        if (realE.compareTo(BigInteger.ZERO) < 0) realE = realE.add(valQ);
        BigInteger realS = w.add(r.multiply(realE)).mod(valQ);

        e[realIndex] = realE;
        s[realIndex] = realS;

        String[] eStr = new String[rangeSize + 1];
        String[] sStr = new String[rangeSize + 1];
        for (int i = 0; i <= rangeSize; i++) {
            eStr[i] = e[i].toString();
            sStr[i] = s[i].toString();
        }

        return new OverallZkpDto(eStr, sStr, alphaSigma.toString(), betaSigma.toString());
    }

    // tests for verifyGeneralizedDisjunctiveZkp

    @Test
    void shouldVerifySuccessfully_WhenChoiceIsAtMinimumBoundary() {
        int min = 1;
        int max = 4;
        BigInteger r = new BigInteger("3968");

        ProofPayload payload = generateGeneralizedDisjunctiveZkp(1, r, h, min, max);

        boolean isValid = verifierService.verifyGeneralizedDisjunctiveZkp(
            electionId, payload.x(), payload.y(), payload.zkp(), h, min, max
        );

        assertTrue(isValid, "Verifier should accept a valid proof at the minimum boundary using real hashing.");
    }

    @Test
    void shouldVerifySuccessfully_WhenChoiceIsAtMaximumBoundary() {
        int min = 1;
        int max = 4;
        BigInteger r = new BigInteger("58799");

        ProofPayload payload = generateGeneralizedDisjunctiveZkp(4, r, h, min, max);

        boolean isValid = verifierService.verifyGeneralizedDisjunctiveZkp(
            electionId, payload.x(), payload.y(), payload.zkp(), h, min, max
        );

        assertTrue(isValid, "Verifier should accept a valid proof at the maximum boundary using real hashing.");
    }

    @Test
    void shouldFailVerification_WhenProofArraysDoNotMatchRangeSize() {
        int min = 1;
        int max = 4;

        DisjunctiveZkpDto tamperedZkp = new DisjunctiveZkpDto(
            new String[]{"1", "2", "3"},
            new String[]{"1", "2", "3"}
        );

        boolean isValid = verifierService.verifyGeneralizedDisjunctiveZkp(
            electionId, "10", "20", tamperedZkp, h, min, max
        );

        assertFalse(isValid, "Verifier must reject proofs where array length doesn't exactly match max - min + 1.");
    }

    @Test
    void shouldFailVerification_WhenSignatureIsTampered() {
        int min = 1;
        int max = 4;
        BigInteger r = new BigInteger("408970");

        ProofPayload payload = generateGeneralizedDisjunctiveZkp(2, r, h, min, max);

        String[] tamperedS = payload.zkp().s().clone();
        tamperedS[0] = new BigInteger(tamperedS[0]).add(BigInteger.ONE).toString();
        DisjunctiveZkpDto tamperedZkp = new DisjunctiveZkpDto(payload.zkp().e(), tamperedS);

        boolean isValid = verifierService.verifyGeneralizedDisjunctiveZkp(
            electionId, payload.x(), payload.y(), tamperedZkp, h, min, max
        );

        assertFalse(isValid, "Verifier must reject the proof if the cryptographic math has been tampered with.");
    }

    // tests for verifyOverallZkp

    @Test
    void verifyOverallZkp_ShouldVerifySuccessfully_WhenProofIsValid() {
        BigInteger rTotal = new BigInteger("1512412");

        OverallZkpDto validZkp = generateOverallZkp(1L, rTotal);

        boolean isValid = verifierService.verifyOverallZkp(electionId, validZkp, h, 1L);

        assertTrue(isValid, "Verifier should accept a valid Overall ZKP for the correct sum.");
    }

    @Test
    void verifyOverallZkp_ShouldFail_WhenExpectedKIsWrong() {
        BigInteger rTotal = new BigInteger("196895");

        OverallZkpDto validZkp = generateOverallZkp(1L, rTotal);

        long wrongExpectedK = 0L;

        boolean isValid = verifierService.verifyOverallZkp(electionId, validZkp, h, wrongExpectedK);

        assertFalse(isValid, "Verifier must reject the proof if the expected sum does not match the encrypted sum.");
    }

    @Test
    void verifyOverallZkp_ShouldFail_WhenSignatureIsTampered() {
        long expectedK = 1L;
        BigInteger rTotal = new BigInteger("189795");

        OverallZkpDto validZkp = generateOverallZkp(expectedK, rTotal);

        String tamperedS = new BigInteger(validZkp.paramB()[0]).add(BigInteger.ONE).toString();
        OverallZkpDto tamperedZkp = new OverallZkpDto(
            validZkp.paramA(), new String[]{tamperedS}, validZkp.x(), validZkp.y()
        );

        boolean isValid = verifierService.verifyOverallZkp(electionId, tamperedZkp, h, expectedK);

        assertFalse(isValid, "Verifier must reject the proof if the 's' response signature is altered.");
    }

    @Test
    void verifyOverallZkp_ShouldFail_WhenChallengeEIsTampered() {
        long expectedK = 1L;
        BigInteger rTotal = new BigInteger("157070");

        OverallZkpDto validZkp = generateOverallZkp(expectedK, rTotal);

        String tamperedE = new BigInteger(validZkp.paramA()[0]).add(BigInteger.ONE).toString();
        OverallZkpDto tamperedZkp = new OverallZkpDto(
            new String[]{tamperedE}, validZkp.paramB(), validZkp.x(), validZkp.y()
        );

        boolean isValid = verifierService.verifyOverallZkp(electionId, tamperedZkp, h, expectedK);

        assertFalse(isValid, "Verifier must reject the proof if the 'e' challenge hash is tampered with.");
    }

    @Test
    void verifyOverallZkp_ShouldFail_WhenValuesAreOutsideQBounds() {
        long expectedK = 1L;
        BigInteger rTotal = new BigInteger("15");
        OverallZkpDto validZkp = generateOverallZkp(expectedK, rTotal);

        // set e to be exactly equal to Q (must be < Q)
        String outOfBoundsE = valQ.toString();
        OverallZkpDto tamperedZkp = new OverallZkpDto(
            new String[]{outOfBoundsE}, validZkp.paramB(), validZkp.x(), validZkp.y()
        );

        boolean isValid = verifierService.verifyOverallZkp(electionId, tamperedZkp, h, expectedK);

        assertFalse(isValid, "Verifier must reject the proof immediately if 'e' or 's' is >= Q.");
    }

    //Tests for blank proof
    @Test
    void verifyBlankProof_ShouldVerifySuccessfully_WhenMZeroIsZero() {
        BigInteger r = new BigInteger("215253");
        BigInteger rZero = new BigInteger("215253");
        alphaZ = valG.modPow(rZero, valP);
        betaZ = h.modPow(rZero, valP).multiply(valG.modPow(BigInteger.ZERO, valP)).mod(valP);

        BigInteger rSigma = new BigInteger("215253");
        alphaS = valG.modPow(rSigma, valP);
        betaS = h.modPow(rSigma, valP).multiply(valG.modPow(BigInteger.ONE, valP)).mod(valP);

        BlankProofDto proof = generateValidBlankProof(0, alphaZ, betaZ, alphaS, betaS, r);

        boolean isValid = verifierService.verifyBlankProof(electionId, proof, h);
        assertTrue(isValid, "Verifier should accept a blank proof when mZero is 0.");
    }

    @Test
    void verifyBlankProof_ShouldVerifySuccessfully_WhenMZeroIsOne() {
        BigInteger r = new BigInteger("215253");
        BigInteger alphaZ_blank = valG.modPow(r, valP);
        BigInteger betaZ_blank = h.modPow(r, valP).multiply(valG.modPow(BigInteger.ONE, valP)).mod(valP);

        BigInteger alphaS_blank = valG.modPow(r, valP);
        BigInteger betaS_blank = h.modPow(r, valP).multiply(valG.modPow(BigInteger.ZERO, valP)).mod(valP);
        BlankProofDto proof = generateValidBlankProof(1, alphaZ_blank, betaZ_blank, alphaS_blank, betaS_blank, r);

        boolean isValid = verifierService.verifyBlankProof(electionId, proof, h);
        assertTrue(isValid, "Verifier should accept a blank proof when mZero is 1.");
    }

    @Test
    void verifyBlankProof_ShouldFail_WhenProofIsTampered() {
        BigInteger r = new BigInteger("215253");
        BigInteger rZero = new BigInteger("215253");
        alphaZ = valG.modPow(rZero, valP);
        betaZ = h.modPow(rZero, valP).multiply(valG.modPow(BigInteger.ZERO, valP)).mod(valP);

        BigInteger rSigma = new BigInteger("215253");
        alphaS = valG.modPow(rSigma, valP);
        betaS = h.modPow(rSigma, valP).multiply(valG.modPow(BigInteger.ONE, valP)).mod(valP);

        BlankProofDto validProof = generateValidBlankProof(0, alphaZ, betaZ, alphaS, betaS, r);

        BlankProofDto tamperedProof = new BlankProofDto(
            new BigInteger(validProof.ezero()).add(BigInteger.ONE).toString(),
            validProof.szero(), validProof.esigma(), validProof.ssigma(),
            validProof.alphaZero(), validProof.betaZero(), validProof.alphaSigma(), validProof.betaSigma()
        );

        boolean isValid = verifierService.verifyBlankProof(electionId, tamperedProof, h);
        assertFalse(isValid, "Verifier must reject tampered blank proof data.");
    }

    //Tests for verifyOverallProofEmptyBallot
    @Test
    void verifyOverallProofEmptyBallot_ShouldVerify_WhenStandardVoteIsCast() {
        int min = 1; int max = 4;
        BigInteger r = new BigInteger("215253");
        int m = 2;

        // zero option is 0 and sigma sum is 2
        BigInteger alphaZ = valG.modPow(r, valP);
        BigInteger betaZ = h.modPow(r, valP).multiply(valG.modPow(BigInteger.ZERO, valP)).mod(valP);
        BigInteger alphaS = valG.modPow(r, valP);
        BigInteger betaS = h.modPow(r, valP).multiply(valG.modPow(BigInteger.valueOf(m), valP)).mod(valP);

        // wrapper DTO just to pass the ciphertexts to the backend
        BlankProofDto ciphertextDto = new BlankProofDto(
            "0", "0", "0", "0", // Dummy proof data - verifier ignores this here
            alphaZ.toString(), betaZ.toString(), alphaS.toString(), betaS.toString()
        );

        OverallZkpDto proof = generateValidOverallEmptyBallotProof(m, 0, r, min, max, ciphertextDto);

        boolean isValid = verifierService.verifyOverallProofEmptyBallot(electionId, ciphertextDto, proof, h, min, max);
        assertTrue(isValid, "Verifier should accept a standard vote where mZero=0 and m is within range.");
    }

    @Test
    void verifyOverallProofEmptyBallot_ShouldVerify_WhenEmptyBallotIsCast() {
        int min = 1; int max = 4;
        BigInteger r = new BigInteger("215253");

        // zero option is 1 and sigma sum is 0
        BigInteger alphaZ = valG.modPow(r, valP);
        BigInteger betaZ = h.modPow(r, valP).multiply(valG.modPow(BigInteger.ONE, valP)).mod(valP);
        BigInteger alphaS = valG.modPow(r, valP);
        BigInteger betaS = h.modPow(r, valP).multiply(valG.modPow(BigInteger.ZERO, valP)).mod(valP);

        BlankProofDto ciphertextDto = new BlankProofDto(
            "0", "0", "0", "0",
            alphaZ.toString(), betaZ.toString(), alphaS.toString(), betaS.toString()
        );

        OverallZkpDto proof = generateValidOverallEmptyBallotProof(0, 1, r, min, max, ciphertextDto);

        boolean isValid = verifierService.verifyOverallProofEmptyBallot(electionId, ciphertextDto, proof, h, min, max);
        assertTrue(isValid, "Verifier should accept an empty ballot where mZero=1 and Sigma encrypts 0.");
    }

    @Test
    void verifyOverallProofEmptyBallot_ShouldFail_WhenProofIsTampered() {
        int min = 1; int max = 4;
        BigInteger r = new BigInteger("215253");
        int m = 2;

        BigInteger alphaZ = valG.modPow(r, valP);
        BigInteger betaZ = h.modPow(r, valP).multiply(valG.modPow(BigInteger.ZERO, valP)).mod(valP);
        BigInteger alphaS = valG.modPow(r, valP);
        BigInteger betaS = h.modPow(r, valP).multiply(valG.modPow(BigInteger.valueOf(m), valP)).mod(valP);

        BlankProofDto ciphertextDto = new BlankProofDto(
            "0", "0", "0", "0",
            alphaZ.toString(), betaZ.toString(), alphaS.toString(), betaS.toString()
        );

        OverallZkpDto validProof = generateValidOverallEmptyBallotProof(m, 0, r, min, max, ciphertextDto);

        // tamper with the very first signature response (s[0])
        String[] tamperedS = validProof.paramB().clone();
        tamperedS[0] = new BigInteger(tamperedS[0]).add(BigInteger.ONE).toString();

        OverallZkpDto tamperedProof = new OverallZkpDto(
            validProof.paramA(), tamperedS, validProof.x(), validProof.y()
        );

        boolean isValid = verifierService.verifyOverallProofEmptyBallot(electionId, ciphertextDto, tamperedProof, h, min, max);
        assertFalse(isValid, "Verifier must reject the proof if the 's' array is mathematically altered.");
    }

    //Tests for hashing and serialization methods

    @Test
    void hashToBigIntModQ_ShouldReturnConsistentHashForSameInputs() {
        List<Object> items = List.of(new BigInteger("123"), "TEST_STRING", new BigInteger("456"));

        BigInteger hash1 = verifierService.hashToBigIntModQ(electionId, "OVERALL", items);
        BigInteger hash2 = verifierService.hashToBigIntModQ(electionId, "OVERALL", items);

        assertEquals(hash1, hash2, "Hashing the exact same inputs should return the same hash.");
        assertTrue(hash1.compareTo(valQ) < 0, "The resulting hash1 must be strictly less than valQ.");
        assertTrue(hash1.compareTo(BigInteger.ZERO) >= 0, "The resulting hash1 must be positive.");
        assertTrue(hash2.compareTo(valQ) < 0, "The resulting hash2 must be strictly less than valQ.");
        assertTrue(hash2.compareTo(BigInteger.ZERO) >= 0, "The resulting hash2 must be positive.");
    }

    @Test
    void hashToBigIntModQ_ShouldProduceDifferentHashesForDifferentLabelsOrItems() {
        List<Object> items = List.of(new BigInteger("123"));

        BigInteger baseHash = verifierService.hashToBigIntModQ(electionId, "LABEL_A", items);
        BigInteger diffLabelHash = verifierService.hashToBigIntModQ(electionId, "LABEL_B", items);

        List<Object> diffItems = List.of(new BigInteger("124"));
        BigInteger diffItemsHash = verifierService.hashToBigIntModQ(electionId, "LABEL_A", diffItems);

        assertNotEquals(baseHash, diffLabelHash, "Changing the label should change the hash.");
        assertNotEquals(baseHash, diffItemsHash, "Changing the input items should change the hash.");
    }

    @Test
    void serializeAndPushItem_ShouldSkipUnsupportedTypesGracefully() {
        List<Object> validItems = List.of(new BigInteger("999"), "VALID");
        List<Object> mixedItems = new ArrayList<>();
        mixedItems.add(new BigInteger("999"));
        mixedItems.add(true); // Should be skipped
        mixedItems.add("VALID");

        BigInteger hash1 = verifierService.hashToBigIntModQ(electionId, "TEST", validItems);
        BigInteger hash2 = verifierService.hashToBigIntModQ(electionId, "TEST", mixedItems);

        assertEquals(hash1, hash2, "Unsupported data types should be ignored without affecting the hash.");
    }

    @Test
    void serializeAndPushItem_ShouldCorrectlyUpdateDigest() {
        SHA256Digest emptyDigest = new SHA256Digest();
        byte[] emptyHashBytes = new byte[emptyDigest.getDigestSize()];
        emptyDigest.doFinal(emptyHashBytes, 0);
        BigInteger hashOfNothing = new BigInteger(emptyHashBytes);

        SHA256Digest testDigest = new SHA256Digest();
        List<Object> items = List.of("A", new BigInteger("100"));

        verifierService.serializeAndPushItem(testDigest, items);

        byte[] resultHashBytes = new byte[testDigest.getDigestSize()];
        testDigest.doFinal(resultHashBytes, 0);
        BigInteger resultHash = new BigInteger(resultHashBytes);

        assertNotEquals(hashOfNothing, resultHash,
            "The digest must be mutated after serializeAndPushItem is called.");
    }
}

// AI Disclosure. With the help of AI, I have translated code from frontend (JS) to backend (Java) - the content was checked
