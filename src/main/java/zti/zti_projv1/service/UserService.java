package zti.zti_projv1.service;

import zti.zti_projv1.model.User;

public interface UserService {
    User registerNewUser(String username, String password);
    boolean usernameExists(String username);
}