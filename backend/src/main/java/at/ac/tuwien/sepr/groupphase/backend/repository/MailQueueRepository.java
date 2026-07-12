package at.ac.tuwien.sepr.groupphase.backend.repository;

import at.ac.tuwien.sepr.groupphase.backend.entity.MailQueueEntry;
import at.ac.tuwien.sepr.groupphase.backend.entity.MailStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
public interface MailQueueRepository extends JpaRepository<MailQueueEntry, Long> {

    /**
     * Claims the next pending mails, oldest first, taking a write lock on the selected rows so that
     * concurrent dispatcher runs cannot pick up the same entry twice. The caller is expected to flip
     * the returned entries to {@link MailStatus#SENDING} within the same transaction.
     *
     * @param status   the status to select (typically {@link MailStatus#PENDING})
     * @param pageable limits how many entries are claimed at once
     * @return the locked entries ready for dispatch
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM MailQueueEntry m WHERE m.status = :status ORDER BY m.createdAt ASC, m.id ASC")
    List<MailQueueEntry> findClaimableMails(@Param("status") MailStatus status, Pageable pageable);

    /**
     * Counts mails that were handed to the mail server after the given cut-off, used to enforce the
     * rolling-minute rate limit.
     *
     * @param cutoff lower bound (exclusive) for {@code sentAt}
     * @return number of mails sent since the cut-off
     */
    long countBySentAtAfter(OffsetDateTime cutoff);

    long countByStatus(MailStatus status);
}
