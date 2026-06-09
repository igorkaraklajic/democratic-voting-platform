package at.ac.tuwien.sepr.groupphase.backend.service;

import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.DisjunctiveZkpDto;
import at.ac.tuwien.sepr.groupphase.backend.dto.ballot.OverallZkpDto;

import java.math.BigInteger;

public interface ZkpVerificationService {

    /**
     * Verifies the disjunctive validity proof (Disjunctive Zero Knowledge Proof) for an individual ballot option.
     *
     * @param stringX The public blinding component x = g^r mod P
     * @param stringY The encrypted payload
     * @param zkp Dto containing the variables to conduct the zkp
     * @param h public key of the election
     * @return true if the verification is successful and false if not
     */
    boolean verifyDisjunctiveZkp(String stringX, String stringY, DisjunctiveZkpDto zkp, BigInteger h);

    /**
     * Verifies the Overall ZKP across all options in a question.
     *
     * @param zkp the Zero Knowledge Proof that across all options only one got picked
     * @param h public key of the election
     * @param varK amount of expected ticks
     * @return true if the verification is successful and false if not
     */
    boolean verifyOverallZkp(OverallZkpDto zkp, BigInteger h, long varK);
}
