package com.cachewise.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.cachewise.repository.QueryLogRepository;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock QueryLogRepository repository;
    @InjectMocks AnalyticsService service;

    @Test
    void analyticsQueriesAreScopedToAuthenticatedOwnerAndNamespace() {
        when(repository.countByOwnerUsernameAndNamespace("alice", "demo")).thenReturn(2L);
        when(repository.countByOwnerUsernameAndNamespaceAndCacheStatus("alice", "demo", "HIT")).thenReturn(1L);
        when(repository.countByOwnerUsernameAndNamespaceAndCacheStatus("alice", "demo", "MISS")).thenReturn(1L);
        when(repository.countByOwnerUsernameAndNamespaceAndModelCalled("alice", "demo", true)).thenReturn(1L);
        when(repository.findAverageLatency("alice", "demo", "HIT")).thenReturn(10.0);
        when(repository.findAverageLatency("alice", "demo", "MISS")).thenReturn(100.0);
        when(repository.findOverallAverageLatency("alice", "demo")).thenReturn(55.0);

        var result = service.getAnalytics("alice", "demo");

        assertEquals(2L, result.get("totalQueries"));
        assertEquals(50.0, result.get("hitRatePercentage"));
        verify(repository).countByOwnerUsernameAndNamespace("alice", "demo");
        verify(repository, never()).countByOwnerUsernameAndNamespace("bob", "demo");
    }
}
