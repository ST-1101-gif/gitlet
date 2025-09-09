package gitlet;

// TODO: any imports you need here

import java.io.Serializable;
import java.util.*;

/** Represents a gitlet commit object.
 *  TODO: It's a good idea to give a description here of what else this Class
 *  does at a high level.
 *
 *  @author TODO
 */
public class Commit implements Serializable, Dumpable, GitletObject {
    /**
     * TODO: add instance variables here.
     *
     * List all instance variables of the Commit class here with a useful
     * comment above them describing what that variable represents and how that
     * variable is used. We've provided one example for `message`.
     */

    /** the SHA1 ID of this Comment */
    private String ID;


    /** The IDs of parents of this Commit
     * the first parent and the second (if exists), in order. */
    private List<String> parent;

    /** The timestamp of this Commit */
    private Date time;

    /** The message of this Commit. */
    private String message;

    /** The blobs in this Commit */
    private Map<String, String> blobs;

    /** constructors */
    public Commit() {
        time = new Date(0L);
        message = "initial commit";
        setBlobs(new TreeMap<String, String>());
        setParent();
        generateID();
    }

    public Commit(String msg) {
        time = new Date();
        message = msg;
    }

    @Override
    public void dump() {
        System.out.printf("message:%s%n", message);
        System.out.println("parent: " + parent);
        System.out.println("blobs: " + blobs);
    }

    /** check if this Commit is a merge commit */
    public boolean isMerge() {
        return parent.size() == 2;
    }

    public void setParent(String... parentIDs) {
        parent = new ArrayList<String>();
        for (String p : parentIDs) {
            parent.add(p);
        }
    }

    public void generateID() {
        List<Object> text = new ArrayList<>();
        for (String p : parent) {
            text.add(p);
        }
        text.add(time.toString());
        text.add(message);
        for (String f : blobs.keySet()) {
            text.add(f);
            text.add(blobs.get(f));
        }
        ID = Utils.sha1(text);
    }

    @Override
    public String ID() {
        return ID;
    }

    public Map<String, String> blobs() {
        return blobs;
    }

    public void setBlobs(Map<String, String> blobs) {
        this.blobs = blobs;
    }

    @Override
    public String toString() {
        if (isMerge()) {
            return "commit " + ID() + "\n"
                    + "Merge: " + parent.get(0).substring(0,7) + " " + parent.get(1).substring(0,7) + "\n"
                    + "Date: " + time.toString() + "\n"
                    + message + "\n";
        }
        return "commit " + ID() + "\n"
                + "Date: " + time.toString() + "\n"
                + message + "\n";
    }

    public List<String> parent() {
        return parent;
    }

    public boolean msgMatch(String msg) {
        return message.equals(msg);
    }
}
