package at.ac.tuwien.sepr.groupphase.backend.service.impl;

import at.ac.tuwien.sepr.groupphase.backend.config.CryptoConstants;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.DisjunctiveZkpDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.OverallZkpDto;
import at.ac.tuwien.sepr.groupphase.backend.exception.ValidationListException;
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

    public boolean verifyDisjunctiveZkp(String stringX, String stringY, DisjunctiveZkpDto zkp, BigInteger h) {
        try {

            if (stringX == null || stringY == null || zkp == null || h == null) {
                log.debug("verifyDisjunctive ZKP failed! if (stringX == null (is {}) || stringY == null (is {}) || zkp == null (is {}) || h == null (is {}))",
                    stringX, stringY, zkp, h);
                throw new IllegalArgumentException("Input arguments cannot be null");
            }

            BigInteger zkpX;
            BigInteger zkpY;
            BigInteger e0;
            BigInteger e1;
            BigInteger s0;
            BigInteger s1;
            try {
                zkpX = new BigInteger(stringX);
                zkpY = new BigInteger(stringY);
                e0 = new BigInteger(zkp.e0());
                e1 = new BigInteger(zkp.e1());
                s0 = new BigInteger(zkp.s0());
                s1 = new BigInteger(zkp.s1());
            } catch (NumberFormatException e) {
                log.debug("Converting to Bigint Failed");
                return false;
            }

            if (e0.compareTo(valQ) >= 0 || e1.compareTo(valQ) >= 0 || s0.compareTo(valQ) >= 0 || s1.compareTo(valQ) >= 0) {
                log.debug("Call of verifyDisjunctiveZkp() with invalid e0, e1, s0 or s1");
                return false;
            }

            BigInteger a0 = valG.modPow(s0, valP).multiply(zkpX.modPow(valQ.subtract(e0), valP)).mod(valP);
            BigInteger b0 = h.modPow(s0, valP).multiply(zkpY.modPow(valQ.subtract(e0), valP)).mod(valP);
            BigInteger a1 = valG.modPow(s1, valP).multiply(zkpX.modPow(valQ.subtract(e1), valP)).mod(valP);
            BigInteger yoverG = zkpY.multiply(valG.modInverse(valP)).mod(valP);
            BigInteger b1 = h.modPow(s1, valP).multiply(yoverG.modPow(valQ.subtract(e1), valP)).mod(valP);

            if (zkpX.signum() <= 0 || zkpY.signum() <= 0 || a0.signum() <= 0 || b0.signum() <= 0 || a1.signum() <= 0 || b1.signum() <= 0) {
                log.debug("Wrong signum. zkpX: {},  zkpY {}, a0 {}, b0 {}, a1 {}, b1 {}.",
                    zkpX.signum(), zkpY.signum(), a0.signum(), b0.signum(), a1.signum(), b1.signum());
                return false;
            }

            BigInteger expectedE = hashToBigIntModQ("DISJUNCTIVE", List.of(valG, h, zkpX, zkpY, a0, b0, a1, b1));

            if (e0.add(e1).mod(valQ).equals(expectedE)) {
                log.debug("successfully verified disjunctive ZKP");
                return true;
            } else {
                log.debug("e0.add(e1).mod(valQ).equals(expectedE) FAILED.");
                return false;
            }
        } catch (Exception e) {
            log.debug("Unforeseen exception in verifyDisjunctiveZkp()", e);
            return false;
        }
    }

    public boolean verifyOverallZkp(OverallZkpDto zkp, BigInteger h, long valK) {
        BigInteger valX = new BigInteger(zkp.x());
        BigInteger valY = new BigInteger(zkp.y());
        BigInteger e = new BigInteger(zkp.overallEvalue());
        BigInteger s = new BigInteger(zkp.overallSvalue());

        if (e.compareTo(valQ) >= 0 || s.compareTo(valQ) >= 0) {
            return false;
        }

        BigInteger gpowK = valG.modPow(BigInteger.valueOf(valK), valP);
        BigInteger ydivided = valY.multiply(gpowK.modInverse(valP)).mod(valP);

        BigInteger valA = valG.modPow(s, valP).multiply(valX.modPow(valQ.subtract(e), valP)).mod(valP);
        BigInteger valB = h.modPow(s, valP).multiply(ydivided.modPow(valQ.subtract(e), valP)).mod(valP);

        if (valX.signum() <= 0 || valY.signum() <= 0 || valA.signum() <= 0 || valB.signum() <= 0) {
            return false;
        }

        BigInteger expectedE = hashToBigIntModQ("OVERALL", List.of(valG, h, valX, ydivided, valA, valB));
        return e.equals(expectedE);
    }

    private BigInteger hashToBigIntModQ(String label, List<Object> items) {
        SHA256Digest digest = new SHA256Digest();

        byte[] domainBytes = label.getBytes(StandardCharsets.UTF_8);
        digest.update(domainBytes, 0, domainBytes.length);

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

        byte[] hash = new byte[digest.getDigestSize()];
        digest.doFinal(hash, 0);

        return new BigInteger(1, hash).mod(valQ);
    }

}

