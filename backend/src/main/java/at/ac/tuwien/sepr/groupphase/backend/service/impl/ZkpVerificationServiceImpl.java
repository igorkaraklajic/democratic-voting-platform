package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.config.CryptoConstants;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.DisjunctiveZkpDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.OverallZkpDto;
import at.ac.tuwien.sepr.groupphase.backend.service.ZkpVerificationService;
import org.bouncycastle.crypto.digests.SHA256Digest;
import org.bouncycastle.util.BigIntegers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class ZkpVerificationServiceImpl implements ZkpVerificationService {

    private static final Logger log = LoggerFactory.getLogger(ZkpVerificationServiceImpl.class);

    // The variables are called val because of checkstyle.
    private final BigInteger valP = CryptoConstants.valP;
    private final BigInteger valQ = CryptoConstants.valQ;
    private final BigInteger valG = CryptoConstants.valG;

    public boolean verifyGeneralizedDisjunctiveZkp(
        BigInteger electionId,
        String stringX,
        String stringY,
        DisjunctiveZkpDto zkp,
        BigInteger h,
        int min,
        int max
    ) {
        try {
            if (stringX == null || stringY == null || zkp == null || h == null) {
                log.debug("Verification failed: Input arguments cannot be null");
                log.debug("Disjunctive ZKP verification failed because at least one required input is missing");
                throw new IllegalArgumentException("Input arguments cannot be null");
            }

            if (min > max) {
                log.debug("Verification failed: min ({}) cannot be greater than max ({})", min, max);
                return false;
            }

            if (zkp.e() == null || zkp.s() == null) {
                log.debug("Verification failed: ZKP arrays 'e' or 's' are null");
                return false;
            }

            int rangeSize = max - min + 1;
            if (zkp.e().length != rangeSize || zkp.s().length != rangeSize) {
                log.debug("ZKP arrays size mismatch. Expected range size: {}, but got e: {}, s: {}",
                    rangeSize, zkp.e().length, zkp.s().length);
                return false;
            }

            BigInteger zkpX;
            BigInteger zkpY;
            BigInteger[] evalues = new BigInteger[rangeSize];
            BigInteger[] svalues = new BigInteger[rangeSize];

            try {
                zkpX = new BigInteger(stringX);
                zkpY = new BigInteger(stringY);

                for (int i = 0; i < rangeSize; i++) {
                    evalues[i] = new BigInteger(zkp.e()[i]);
                    svalues[i] = new BigInteger(zkp.s()[i]);
                }
            } catch (NumberFormatException e) {
                log.debug("Converting payload strings to BigInteger failed");
                log.debug("Disjunctive ZKP verification failed because a numeric value could not be parsed");
                return false;
            }

            if (zkpX.compareTo(BigInteger.ZERO) <= 0 || zkpY.compareTo(BigInteger.ZERO) <= 0) {
                log.debug("ElGamal ciphertext parts X or Y must be positive.");
                return false;
            }

            for (int i = 0; i < rangeSize; i++) {
                BigInteger ei = evalues[i];
                BigInteger si = svalues[i];

                if (ei.compareTo(valQ) >= 0 || ei.compareTo(BigInteger.ZERO) < 0
                    || si.compareTo(valQ) >= 0 || si.compareTo(BigInteger.ZERO) < 0) {
                    log.debug("Invalid bounds for e[{}] or s[{}] against group order Q", i, i);
                    return false;
                }
            }

            List<BigInteger> hashComponents = new ArrayList<>(List.of(valG, h, zkpX, zkpY));
            BigInteger sumE = BigInteger.ZERO;

            for (int i = 0; i < rangeSize; i++) {
                BigInteger currentChoice = BigInteger.valueOf(min + i);
                BigInteger ei = evalues[i];
                BigInteger si = svalues[i];

                BigInteger invEi = valQ.subtract(ei);

                // a_i = g^(s_i) * x^(Q - e_i) mod P
                BigInteger ai = valG.modPow(si, valP)
                                    .multiply(zkpX.modPow(invEi, valP))
                                    .mod(valP);

                // y / g^m
                BigInteger gtom = valG.modPow(currentChoice, valP);
                BigInteger invgtom = gtom.modInverse(valP);
                BigInteger yoverg = zkpY.multiply(invgtom).mod(valP);

                // b_i = h^(s_i) * (y / g^choice)^(Q - e_i) mod P
                BigInteger bi = h.modPow(si, valP)
                                 .multiply(yoverg.modPow(invEi, valP))
                                 .mod(valP);

                if (ai.compareTo(BigInteger.ZERO) <= 0 || bi.compareTo(BigInteger.ZERO) <= 0) {
                    log.debug("Reconstructed values signature check failed at index {}", i);
                    return false;
                }

                hashComponents.add(ai);
                hashComponents.add(bi);

                sumE = sumE.add(ei).mod(valQ);
            }

            BigInteger expectedE = hashToBigIntModQ(electionId, "DISJUNCTIVE", hashComponents);

            if (sumE.equals(expectedE)) {
                log.debug("Successfully verified generalized disjunctive ZKP range [{}-{}].", min, max);
                return true;
            } else {
                log.debug("Verification failed: Sum of commitments e ({}) does not equal expected hash challenge ({}).", sumE, expectedE);
                return false;
            }

        } catch (Exception e) {

            log.debug("Disjunctive ZKP verification failed with unexpected exception", e);
            return false;
        }
    }

    public boolean verifyOverallZkp(BigInteger electionId, OverallZkpDto zkp, BigInteger h, long valK) {
        BigInteger valX = new BigInteger(zkp.x());
        BigInteger valY = new BigInteger(zkp.y());
        BigInteger e = new BigInteger(zkp.paramA()[0]);
        BigInteger s = new BigInteger(zkp.paramB()[0]);

        if (e.compareTo(valQ) >= 0 || s.compareTo(valQ) >= 0) {
            log.debug("Overall ZKP verification failed because e or s is outside q");
            return false;
        }

        BigInteger gpowK = valG.modPow(BigInteger.valueOf(valK), valP);
        BigInteger ydivided = valY.multiply(gpowK.modInverse(valP)).mod(valP);

        BigInteger valA = valG.modPow(s, valP).multiply(valX.modPow(valQ.subtract(e), valP)).mod(valP);
        BigInteger valB = h.modPow(s, valP).multiply(ydivided.modPow(valQ.subtract(e), valP)).mod(valP);

        if (valX.signum() <= 0 || valY.signum() <= 0 || valA.signum() <= 0 || valB.signum() <= 0) {
            log.debug("Overall ZKP verification failed because a value signum was not positive");
            return false;
        }

        BigInteger expectedE = hashToBigIntModQ(electionId, "OVERALL", List.of(valG, h, valX, ydivided, valA, valB));
        return e.equals(expectedE);
    }

    private BigInteger hashToBigIntModQ(BigInteger electionId, String label, List<?> items) {
        log.trace("hashToBigIntModQ(label={}, items={})", label, items.size());

        SHA256Digest digest = new SHA256Digest();

        byte[] domainBytes = label.getBytes(StandardCharsets.UTF_8);
        digest.update(domainBytes, 0, domainBytes.length);

        serializeAndPushItem(digest, List.of(electionId.toString()));
        serializeAndPushItem(digest, items);

        byte[] hash = new byte[digest.getDigestSize()];
        digest.doFinal(hash, 0);

        return new BigInteger(1, hash).mod(valQ);
    }

    /**
     * Serializes a single item (BigInt or string) with a 4-byte length prefix
     * and pushes the resulting byte arrays into the provided collection.
     *
     * @param items - The list of items to serialize
     * @param digest - The target collecting the bytes
     */
    private void serializeAndPushItem(SHA256Digest digest, List<?> items) {
        for (Object item : items) {
            byte[] itemBytes;
            if (item instanceof BigInteger bigIntItem) {
                itemBytes = BigIntegers.asUnsignedByteArray(bigIntItem);
            } else if (item instanceof String srtItem) {
                itemBytes = srtItem.getBytes(StandardCharsets.UTF_8);
            } else {
                continue;
            }

            byte[] lenBytes = ByteBuffer.allocate(4).putInt(itemBytes.length).array();
            digest.update(lenBytes, 0, lenBytes.length);
            digest.update(itemBytes, 0, itemBytes.length);
        }
    }

}

