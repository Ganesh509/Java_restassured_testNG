package com.api.framework.services;

import com.api.framework.api.APIClient;
import com.api.framework.model.User;
import io.restassured.response.Response;

public class UserService extends BaseService {

    public UserService(APIClient apiClient) {
        super(apiClient);
    }

    public Response getAllUsers() {
        return apiClient.get("/users");
    }

    public Response getUserById(int userId) {
        return apiClient.get("/users/" + userId);
    }

    public Response createUser(User user) {
        return apiClient.post("/users", user);
    }

    public Response updateUser(int userId, User user) {
        return apiClient.put("/users/" + userId, user);
    }

    public Response deleteUser(int userId) {
        return apiClient.delete("/users/" + userId);
    }

    public User asUser(Response response) {
        return response.as(User.class);
    }
}
