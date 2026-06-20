package at.ac.tuwien.sepr.groupphase.backend.unittests;

import at.ac.tuwien.sepr.groupphase.backend.entity.Election;
import at.ac.tuwien.sepr.groupphase.backend.repository.ElectionRepository;
import at.ac.tuwien.sepr.groupphase.backend.service.impl.ElectionProcessor;
import at.ac.tuwien.sepr.groupphase.backend.service.impl.ElectionScheduleService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ElectionScheduleServiceTest {

    @Mock
    private ElectionRepository electionRepository;

    @Mock
    private ElectionProcessor electionProcessor;

    @InjectMocks
    private ElectionScheduleService electionScheduleService;

    @Test
    void updateElectionStatus_ShouldProcessStartStopAndResendMails() {
        Election toStart = new Election();
        toStart.setId(10L);

        Election toStop = new Election();
        toStop.setId(20L);

        Election withPending = new Election();
        withPending.setId(30L);

        // Mock Repository query returns
        when(electionRepository.getElectionsToStart()).thenReturn(List.of(toStart));
        when(electionRepository.getElectionsToStop()).thenReturn(List.of(toStop));
        when(electionRepository.getActiveElectionsWithPendingVoters()).thenReturn(List.of(withPending));

        electionScheduleService.updateElectionStatus();

        // Verify scheduling
        verify(electionProcessor, times(1)).startSingleElection(10L);
        verify(electionProcessor, times(1)).stopSingleElection(20L);
        verify(electionProcessor, times(1)).sendMailsToPendingVoters(withPending);
    }
}