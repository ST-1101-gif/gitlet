package gitlet;

import java.io.File;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class Blob implements Serializable, Dumpable, GitletObject {
    private String ID;
    private String filename;
    private byte[] content;

    /** constructor */
    public Blob(File f) {
        filename = f.getName();
        content = Utils.readContents(f);
        generateID();
    }

    @Override
    public void dump() {
        System.out.printf("filename:%s%n", filename);
    }

    public void generateID() {
        List<Object> text = new ArrayList<>();
        text.add(filename);
        text.add(content);
        ID = Utils.sha1(text);
    }

    @Override
    public String ID() {
        return ID;
    }

    public void writeContentToFile(File f) {
        Utils.writeContents(f, content);
    }

    public byte[] content() {
        return content;
    }
}
