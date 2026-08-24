package com.api.framework.services;

import com.api.framework.api.APIClient;
import com.fasterxml.jackson.databind.ObjectMapper;

public class BaseService {

    protected final APIClient apiClient;
    protected final ObjectMapper objectMapper;

    public BaseService(APIClient apiClient) {
        this.apiClient = apiClient;
        this.objectMapper = new ObjectMapper();
    }

    protected APIClient getApiClient() {
        return apiClient;
    }
}
