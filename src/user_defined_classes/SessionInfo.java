/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package user_defined_classes;

/**
 *
 * @author carl
 */
public class SessionInfo {
    private String username;
    private int userId;
    
    public SessionInfo(String username, int userId) {
        this.username = username;
        this.userId = userId;
    }
    
    public String getUsername() {
        return username;
    }
    
    public int getUserId() {
        return userId;
    }
}
