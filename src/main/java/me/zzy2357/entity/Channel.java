package me.zzy2357.entity;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Channel implements Serializable {
    @Serial
    private static final long serialVersionUID = 2020L;

    private String name;
    private String creator;
    private List<String> members = new ArrayList<>();

    public Channel() {}

    public Channel(String name, String creator) {
        this.name = name;
        this.creator = creator;
        this.members.add(creator);
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCreator() { return creator; }
    public void setCreator(String creator) { this.creator = creator; }

    public List<String> getMembers() { return members; }
    public void setMembers(List<String> members) { this.members = members; }

    public void addMember(String username) { if (!members.contains(username)) members.add(username); }
    public void removeMember(String username) { members.remove(username); }
    public boolean hasMember(String username) { return members.contains(username); }
}
