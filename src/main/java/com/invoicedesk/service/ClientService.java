package com.invoicedesk.service;

import com.invoicedesk.dto.ClientRequest;
import com.invoicedesk.dto.ClientResponse;
import com.invoicedesk.entity.Client;
import com.invoicedesk.entity.User;
import com.invoicedesk.exception.ConflictException;
import com.invoicedesk.exception.ResourceNotFoundException;
import com.invoicedesk.repository.ClientRepository;
import com.invoicedesk.repository.InvoiceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Manages CRUD operations for a freelancer's clients with strict user ownership checks.
 */
@Service
public class ClientService {

    private final ClientRepository clientRepository;
    private final InvoiceRepository invoiceRepository;
    private final ProfileService profileService;

    public ClientService(
            ClientRepository clientRepository,
            InvoiceRepository invoiceRepository,
            ProfileService profileService) {
        this.clientRepository = clientRepository;
        this.invoiceRepository = invoiceRepository;
        this.profileService = profileService;
    }

    @Transactional(readOnly = true)
    public List<ClientResponse> listClients(Long userId) {
        return clientRepository.findByUserIdOrderByNameAsc(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ClientResponse getClient(Long userId, Long clientId) {
        return toResponse(getClientEntity(userId, clientId));
    }

    @Transactional(readOnly = true)
    public Client getClientEntity(Long userId, Long clientId) {
        return clientRepository.findByIdAndUserId(clientId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Client not found"));
    }

    @Transactional
    public ClientResponse createClient(Long userId, ClientRequest request) {
        User user = profileService.getUserEntity(userId);
        Client client = new Client();
        client.setUser(user);
        applyFields(client, request);
        return toResponse(clientRepository.save(client));
    }

    @Transactional
    public ClientResponse updateClient(Long userId, Long clientId, ClientRequest request) {
        Client client = getClientEntity(userId, clientId);
        applyFields(client, request);
        return toResponse(clientRepository.save(client));
    }

    @Transactional
    public void deleteClient(Long userId, Long clientId) {
        Client client = getClientEntity(userId, clientId);
        if (invoiceRepository.existsByClientId(client.getId())) {
            throw new ConflictException("Cannot delete client because they have existing invoices");
        }
        clientRepository.delete(client);
    }

    public ClientResponse toResponse(Client client) {
        ClientResponse dto = new ClientResponse();
        dto.setId(client.getId());
        dto.setName(client.getName());
        dto.setEmail(client.getEmail());
        dto.setPhone(client.getPhone());
        dto.setAddress(client.getAddress());
        dto.setState(client.getState());
        dto.setGstin(client.getGstin());
        dto.setInvoiceCount(invoiceRepository.countByClientId(client.getId()));
        dto.setCreatedAt(client.getCreatedAt());
        return dto;
    }

    private void applyFields(Client client, ClientRequest request) {
        client.setName(request.getName().trim());
        client.setEmail(request.getEmail().trim().toLowerCase());
        client.setPhone(trimOrNull(request.getPhone()));
        client.setAddress(trimOrNull(request.getAddress()));
        client.setState(request.getState().trim());
        client.setGstin(normalizeUpperOrNull(request.getGstin()));
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private String normalizeUpperOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim().toUpperCase();
    }
}
