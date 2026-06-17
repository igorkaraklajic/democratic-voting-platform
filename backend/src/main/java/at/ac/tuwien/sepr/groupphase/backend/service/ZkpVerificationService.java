package at.ac.tuwien.sepr.groupphase.backend.service;

import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.DisjunctiveZkpDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.OverallZkpDto;
import at.ac.tuwien.sepr.groupphase.backend.entity.Election;

import java.math.BigInteger;

public interface ZkpVerificationService {

    /**
     * Verifies the Overall ZKP across all options in a question.
     *
     * @param electionId the election id needed in the hash to prevent replay attacks
     * @param zkp the Zero Knowledge Proof that across all options only one got picked
     * @param h public key of the election
     * @param varK amount of expected ticks
     * @return true if the verification is successful and false if not
     */
    boolean verifyOverallZkp(BigInteger electionId, OverallZkpDto zkp, BigInteger h, long varK);

    /**
     * Verifies the Overall ZKP across all options in a question.
     *
     * @param electionId the election id needed in the hash to prevent replay attacks
     * @param stringX The public blinding component x = g^r mod P
     * @param stringY The encrypted payload
     * @param zkp The Zero Knowledge Proof that across all options only one got picked
     * @param h Public key of the election
     * @param min minimum allowed number for the encrypted vote
     * @param max maximum allowed number for the encrypted vote
     * @return true if the verification is successful and false if not
     */
    boolean verifyGeneralizedDisjunctiveZkp(BigInteger electionId, String stringX, String stringY, DisjunctiveZkpDto zkp, BigInteger h, int min, int max);
}
