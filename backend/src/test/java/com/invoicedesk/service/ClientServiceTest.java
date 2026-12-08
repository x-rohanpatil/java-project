package com.invoicedesk.service;

import com.invoicedesk.dto.ClientRequest;
import com.invoicedesk.entity.Client;
import com.invoicedesk.entity.User;
import com.invoicedesk.exception.ConflictException;
import com.invoicedesk.repository.ClientRepository;
import com.invoicedesk.repository.InvoiceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClientServiceTest {

    @Mock
    private ClientRepository clientRepository;

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private ProfileService profileService;

    @InjectMocks
    private ClientService clientService;

    @Test
    void blocksDeletingClientWithInvoices() {
        Client client = new Client();
        client.setId(10L);
        client.setName("Acme Pvt Ltd");
        when(clientRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(client));
        when(invoiceRepository.existsByClientId(10L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> clientService.deleteClient(1L, 10L));
        verify(clientRepository, never()).delete(any());
    }

    @Test
    void deletesClientWithoutInvoices() {
        Client client = new Client();
        client.setId(11L);
        when(clientRepository.findByIdAndUserId(11L, 1L)).thenReturn(Optional.of(client));
        when(invoiceRepository.existsByClientId(11L)).thenReturn(false);

        clientService.deleteClient(1L, 11L);
        verify(clientRepository).delete(client);
    }

    @Test
    void createsClientForAuthenticatedUser() {
        User user = new User();
        user.setId(1L);
        when(profileService.getUserEntity(1L)).thenReturn(user);
        when(clientRepository.save(any(Client.class))).thenAnswer(inv -> {
            Client saved = inv.getArgument(0);
            saved.setId(25L);
            return saved;
        });
        when(invoiceRepository.countByClientId(25L)).thenReturn(0L);

        ClientRequest req = new ClientRequest();
        req.setName("Bright Pixel Studio");
        req.setEmail("accounts@brightpixel.in");
        req.setState("Karnataka");
        req.setGstin("29aabcb1234c1z5");

        var response = clientService.createClient(1L, req);
        assertEquals(25L, response.getId());
        assertEquals("29AABCB1234C1Z5", response.getGstin());
    }
}
