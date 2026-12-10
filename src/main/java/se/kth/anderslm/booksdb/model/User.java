package se.kth.anderslm.booksdb.model;

import java.time.LocalTime;

public class User{
    private String password;
    private String userName;
    private LocalTime dateOfBirth;
    User(String password, String username)
    {
        this.password = password;

        this.userName = userName;
    }
    LocalTime getDateOfBirth()
    {return dateOfBirth;}
    void setDateOfBirth(LocalTime dateOfBirth)
    {this.dateOfBirth= dateOfBirth;}
    String getPassword(){
        return password;
    }
    String getUsername()
    {return userName;}
}
