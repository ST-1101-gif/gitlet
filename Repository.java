package gitlet;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static gitlet.Utils.*;

/** Represents a gitlet repository.
 *  TODO: It's a good idea to give a description here of what else this Class
 *  does at a high level.
 *
 *  @author TODO
 */
public class Repository {
    /**
     * TODO: add instance variables here.
     *
     * List all instance variables of the Repository class here with a useful
     * comment above them describing what that variable represents and how that
     * variable is used. We've provided two examples for you.
     */

    /** The current working directory. */
    public static final File CWD = new File(System.getProperty("user.dir"));
    /** The .gitlet directory. */
    public static final File GITLET_DIR = join(CWD, ".gitlet");

    /* TODO: fill in the rest of this class. */
    public static final File OBJECTS_DIR = join(GITLET_DIR, "objects");

    public static final File HEAD = join(GITLET_DIR, "HEAD");

    public static final File ADDSTAGE = join(GITLET_DIR, "addstage");

    public static final File RMSTAGE = join(GITLET_DIR, "rmstage");

    public static final File REFS_DIR = join(GITLET_DIR, "refs");

    public static final File HEADS_DIR = join(REFS_DIR, "heads");

    public static void init() {
        GITLET_DIR.mkdir();
        OBJECTS_DIR.mkdir();
        REFS_DIR.mkdir();
        HEADS_DIR.mkdir();
        try {
            HEAD.createNewFile();
            ADDSTAGE.createNewFile();
            RMSTAGE.createNewFile();
        } catch (IOException e) {
            System.out.println("something wrong when creating initial files: " + e.getMessage());
        }
        writeObject(ADDSTAGE, new TreeMap<String, String>());
        writeObject(RMSTAGE, new ArrayList<String>());

        Commit commit = new Commit();
        addObject(commit);
        addBranch("master", commit);

        writeContents(HEAD, "master");
    }

    /** add new branch */
    private static void addBranch(String name, Commit commit) {
        File b = join(HEADS_DIR, name);
        try {
            b.createNewFile();
        } catch(IOException e) {
            System.out.println("something wrong when creating the branch file: " + e.getMessage());
        }
        writeContents(b, commit.ID());
    }

    /** add commits or blobs in the repository */
    private static void addObject(GitletObject obj) {
        String id = obj.ID();
        File f = join(OBJECTS_DIR, id);
        try {
            f.createNewFile();
        } catch(IOException e) {
            System.out.println("something wrong when creating file: " + e.getMessage());
        }
        writeObject(f, obj);
    }

    /** get object with the given ID */
    private static GitletObject getObject(String objID) {
        File f = join(OBJECTS_DIR, objID);
        return readObject(f, GitletObject.class);
    }

    /** get commit with the given ID */
    private static Commit getCommit(String commitID) {
        GitletObject o = getObject(commitID);
        if (o instanceof Commit c) {
            return c;
        } else {
            throw new GitletException("No commit with that id exists.");
        }
    }

    /** get blob with the given ID */
    private static Blob getBlob(String blobID) {
        GitletObject o = getObject(blobID);
        if (o instanceof Blob b) {
            return b;
        } else {
            throw new GitletException("No blob with that id exists.");
        }
    }

    /** return current branch name */
    private static String currentBranchName() {
        return readContentsAsString(HEAD);
    }

    /** return curretn branch file */
    private static File currentBranchFile() {
        String currentBranchName = currentBranchName();
        return join(HEADS_DIR, currentBranchName);
    }

    /** get the ID of the current commit */
    private static String currentCommitID() {
        File currentBranch = currentBranchFile();
        return readContentsAsString(currentBranch);
    }

    /** return blobs of the given commit */
    private static Map<String, String> commitFiles(Commit c) {
        return c.blobs();
    }

    /** return current commit */
    private static Commit currentCommit() {
        String currentCommitID = currentCommitID();
        return getCommit(currentCommitID);
    }

    /** blobs of current commit */
    private static Map<String, String> currentFiles() {
        Commit currentCommit = currentCommit();
        return commitFiles(currentCommit);
    }


    /** filenames and corresponding blobs in addstage */
    private static Map<String, String> addstageFiles() {
        return readObject(ADDSTAGE, TreeMap.class);
    }

    /** filenames in rmstage */
    private static List<String> rmstageFiles() {
        return readObject(RMSTAGE, ArrayList.class);
    }

    /** add blob into addstage */
    private static void intoAddstage(String filename, String id) {
        Map<String, String> currentFiles = currentFiles();
        Map<String, String> stagedFiles = addstageFiles();
        if (currentFiles.get(filename) == id) {
            if (stagedFiles.containsKey(filename)) {
                stagedFiles.remove(filename);
                writeObject(ADDSTAGE, (TreeMap)stagedFiles);
            }
            return;
        }
        stagedFiles.put(filename, id);
        writeObject(ADDSTAGE, (TreeMap)stagedFiles);
    }

    /** stage the file in working directory with the given name for addition */
    public static void add(String filename) {
        File workingFile = join(CWD, filename);

        if (!workingFile.exists()) {
            throw new GitletException("File does not exist.");
        }

        Blob b = new Blob(workingFile);
        addObject(b);

        intoAddstage(filename, b.ID());
    }

    /** clear the staging area */
    private static void clearStage() {
        writeObject(ADDSTAGE, new TreeMap<String, String>());
        writeObject(RMSTAGE, new ArrayList<String>());
    }

    /** let current branch point to the given commit */
    private static void updateCurrentBranch(Commit commit) {
        File currentBranch = currentBranchFile();
        writeContents(currentBranch, commit.ID());
    }

    /** let HEAD point to the given branch */
    private static void updateHEAD(String branchName) {
        writeContents(HEAD, branchName);
    }

    /** make a commit with the given message and parents */
    private static void commit(String msg, String...parentIDs) {
        // timestamp and message
        Commit c = new Commit(msg);

        // parent
        c.setParent(parentIDs);

        // blobs
        Map<String, String> commitFiles = currentFiles();
        Map<String, String> addstageFiles = addstageFiles();
        List<String> rmstageFiles = rmstageFiles();

        /** If no files have been staged, abort */
        if (addstageFiles.size() == 0 && rmstageFiles.size() == 0) {
            throw new GitletException("No changes added to the commit.");
        }

        for (String f : addstageFiles.keySet()) {
            commitFiles.put(f, addstageFiles.get(f));
        }
        for (String f : rmstageFiles) {
            commitFiles.remove(f);
        }
        c.setBlobs(commitFiles);
        c.generateID();

        addObject(c);

        clearStage();

        updateCurrentBranch(c);
    }


    /** make a commit whose parent is the current commit */
    public static void commit(String msg) {
        commit(msg, currentCommitID());
    }

    /** stage the file for removal */
    public static void rm(String filename) {
        List<String> rmstageFiles = rmstageFiles();
        Map<String, String> addstageFiles = addstageFiles();
        Map<String, String> currentFiles = currentFiles();
        File workingFile = join(CWD, filename);

        // if the file is staged for addition
        if (addstageFiles.containsKey(filename)) {
            addstageFiles.remove(filename);
            writeObject(ADDSTAGE, (TreeMap)addstageFiles);
        }

        // if the file is tracked
        if (currentFiles.containsKey(filename)) {
            if (workingFile.exists()) {
                workingFile.delete();
            }
            if (!rmstageFiles.contains(filename)) {
                rmstageFiles.add(filename);
                writeObject(RMSTAGE, (ArrayList)rmstageFiles);
            }
        }

        // if neither of above
        if (!currentFiles.containsKey(filename) && !addstageFiles.containsKey(filename)) {
            throw new GitletException("No reason to remove the file.");
        }
    }

    /** Starting at the current head commit,
     * display information about each commit backwards along the commit tree
     * until the initial commit.
     */
    public static void log() {
        String commitID = currentCommitID();
        while (true) {
            Commit c = getCommit(commitID);
            System.out.println("===");
            System.out.println(c.toString());
            if (c.parent().size() > 0) {
                commitID = c.parent().get(0);
            } else {
                break;
            }
        }
    }

    /** return a list of IDs of all objects */
    private static List<String> objIDs() {
        return Utils.plainFilenamesIn(OBJECTS_DIR);
    }

    /** return a list of IDs of all commits */
    private static List<Commit> commits() {
        List<Commit> commits = new ArrayList<>();
        List<String> objIDs = objIDs();
        for (String objID : objIDs) {
            GitletObject o = getObject(objID);
            if (o instanceof Commit c) {
                commits.add(c);
            }
        }
        return commits;
    }

    /** displays information about all commits ever made */
    public static void globalLog() {
        List<Commit> commits = commits();
        for (Commit c : commits) {
            System.out.println("===");
            System.out.println(c.toString());
        }
    }

    /** find all commits with the given message */
    public static void find(String msg) {
        List<Commit> commits = commits();
        int cnt = 0;
        for (Commit c : commits) {
            if (c.msgMatch(msg)) {
                System.out.println(c.ID());
                cnt++;
            }
        }
        if (cnt == 0) {
            throw new GitletException("Found no commit with that message.");
        }
    }

    /** return a list of all branch names */
    private static List<String> branches() {
        return Utils.plainFilenamesIn(HEADS_DIR);
    }

    /** return a list of names of all files untracked in the current commit */
    private static List<String> untrackedFiles() {
        List<String> untracked = new ArrayList<>();
        Map<String, String> currentFiles = currentFiles();
        List<String> workingFiles = Utils.plainFilenamesIn(CWD);
        for (String filename : workingFiles) {
            if (!currentFiles.containsKey(filename)) {
                untracked.add(filename);
            }
        }
        return untracked;
    }

    /** print out status */
    public static void status() {
        // print out branches
        System.out.println("=== Branches ===");
        String currentBranch = currentBranchName();
        System.out.println("*" + currentBranch);
        List<String> branches = branches();
        for (String b : branches) {
            if (!b.equals(currentBranch)) {
                System.out.println(b);
            }
        }
        System.out.println();

        // print out filenames in addstage
        System.out.println("=== Staged Files ===");
        Map<String, String> addstageFiles = addstageFiles();
        for (String f : addstageFiles.keySet()) {
            System.out.println(f);
        }
        System.out.println();

        // print out filenames in rmstage
        System.out.println("=== Removed Files ===");
        List<String> rmstageFiles = rmstageFiles();
        for (String f : rmstageFiles) {
            System.out.println(f);
        }
        System.out.println();

        // print out modifications not staged for commit
        System.out.println("=== Modifications Not Staged For Commit ===");
        Map<String, String> currentFiles = currentFiles();
        for (String filename : currentFiles.keySet()) {
            File f = join(CWD, filename);
            if (f.exists()) {
                Blob workingFile = new Blob(f);
                if (addstageFiles.containsKey(filename)) {
                    if (!workingFile.ID().equals(addstageFiles.get(filename))) {
                        System.out.println(filename + " (modified)");
                    }
                } else {
                    if (!workingFile.ID().equals(currentFiles.get(filename))) {
                        System.out.println(filename + " (modified)");
                    }
                }
            } else {
                if (!rmstageFiles.contains(filename)) {
                    System.out.println(filename + " (deleted)");
                }
            }
        }

        System.out.println();

        // print out untracked files
        System.out.println("=== Untracked Files ===");
        List<String> untrackedFiles = untrackedFiles();
        for (String filename : untrackedFiles) {
                System.out.println(filename);
        }
        System.out.println();
    }


    /** handle prefix commit ID */
    private static String extendPrefix(String prefix) {
        int len = prefix.length();
        List<String> objIDs = objIDs();
        int left = 0;
        int right = objIDs.size() - 1;
        while (left <= right) {
            int mid = (right + left) / 2;
            String midID = objIDs.get(mid);
            int compare = midID.substring(0, len).compareTo(prefix);
            if (compare > 0) {
                right = mid - 1;
            } else if (compare < 0) {
                left = mid + 1;
            } else {
                if (mid > 0) {
                    String leftToMidID = objIDs.get(mid - 1);
                    int compareLeft = leftToMidID.substring(0, len).compareTo(prefix);
                    if (compareLeft == 0) {
                        throw new GitletException("Multiple commits match the prefix ID");
                    }
                }
                if (mid < objIDs.size() - 1) {
                    String rightToMidID = objIDs.get(mid + 1);
                    int compareRight = rightToMidID.substring(0, len).compareTo(prefix);
                    if (compareRight == 0) {
                        throw new GitletException("Multiple commits match the prefix ID");
                    }
                }
                return midID;
            }
        }
        throw new GitletException("No commit with that id exists.");
    }

    /** overwrite files in working directory */
    private static void overwrite(Commit c, String filename) {
        // get history file in the commit
        Map<String, String> blobs = c.blobs();
        if (!blobs.containsKey(filename)) {
            throw new GitletException("File does not exist in that commit.");
        }
        String blobID = blobs.get(filename);
        Blob b = (Blob)getObject(blobID);

        // get working file
        File workingFile = join(CWD, filename);
        if (!workingFile.exists()) {
            try {
                workingFile.createNewFile();
            } catch(IOException e) {
                System.out.println(e.getMessage());
            }
        }

        // overwrite
        b.writeContentToFile(workingFile);
    }

    /** checkout -- [filename] */
    public static void checkoutFileFromHead(String filename) {
        overwrite(currentCommit(), filename);
    }


    /** checkout [commitID] -- [filename] */
    public static void checkoutFileFromCommit(String commitID, String filename) {
        Commit c = getCommit(commitID);
        overwrite(c, filename);
    }

    private static String getCommitIDFromBranchName(String branchName) {
        File f = join(HEADS_DIR, branchName);
        if (!f.exists()) {
            throw new GitletException("No such branch exists.");
        }
        return readContentsAsString(f);
    }

    private static Commit getCommitFromBranchName(String branchName) {
        String commitID = getCommitIDFromBranchName(branchName);
        return getCommit(commitID);
    }

    /** checkout [branchName] */
    public static void checkoutBranch(String branch) {
        String currentBranchName = currentBranchName();
        if (currentBranchName == branch) {
            throw new GitletException("No need to checkout the current branch.");
        }

        List<String> untrackedFiles = untrackedFiles();
        if (untrackedFiles.size() > 0) {
            throw new GitletException("There is an untracked file in the way; delete it, or add and commit it first.");
        }

        Commit c = getCommitFromBranchName(branch);
        Map<String, String> files = commitFiles(c);

        // delete files tracked in the current branch but not present in the checked-out branch
        for (String filename : currentFiles().keySet()) {
            if (!files.containsKey(filename)) {
                File f = join(CWD, filename);
                if (f.exists()) {
                    f.delete();
                }
            }
        }

        // overwrite working directory
        for (String filename : files.keySet()) {
            overwrite(c, filename);
        }

        // HEAD points to the given branch
        updateHEAD(branch);

        // clear staging area
        clearStage();
    }

    /** add new branch */
    public static void branch(String branchName) {
        if (branches().contains(branchName)) {
            throw new GitletException("A branch with that name already exists.");
        }
        addBranch(branchName, currentCommit());
    }

    /** remove the given branch */
    public static void rmBranch(String branchName) {
        if (currentBranchName().equals(branchName)) {
            throw new GitletException("Cannot remove the current branch.");
        }
        if (!branches().contains(branchName)) {
            throw new GitletException("A branch with that name does not exist.");
        }
        File f = join(HEADS_DIR, branchName);
        f.delete();
    }

    /** reset [commitID] */
    public static void reset(String commitID) {
        commitID = extendPrefix(commitID);
        List<String> untracked = untrackedFiles();
        if (untracked.size() > 0) {
            throw new GitletException("There is an untracked file in the way; delete it, or add and commit it first.");
        }

        Commit c = getCommit(commitID);
        Map<String, String> files = commitFiles(c);

        // Checks out all the files tracked by the given commit.
        for (String filename : files.keySet()) {
            overwrite(c, filename);
        }

        // Removes tracked files that are not present in that commit.
        for (String filename : currentFiles().keySet()) {
            if (!commitID.contains(filename)) {
                File f = join(CWD, filename);
                if (f.exists()) {
                    f.delete();
                }
            }
        }

        // Moves the current branch’s head to that commit node.
        updateCurrentBranch(c);

        // The staging area is cleared.
        clearStage();
    }

    /** add a commit's ID into the ancestor map */
    private static void addAncestors(Commit c, Map<String, Integer> ancestors, int level) {
        ancestors.put(c.ID(), level);

        for (String parentID : c.parent()) {
            Commit parentCommit = getCommit(parentID);
            addAncestors(parentCommit, ancestors, level + 1);
        }
    }

    /** return the split point of Commit c and the commit whose ancestors are in map */
    private static String splitPoint(Map<String, Integer> map, Commit c) {
        if (map.containsKey(c.ID())) {
            return c.ID();
        }
        int minLevel = map.size();
        String latest = null;
        for (String p : c.parent()) {
            Commit parentCommit = getCommit(p);
            String split = splitPoint(map, parentCommit);
            int level = map.get(split);
            if (level < minLevel) {
                minLevel = level;
                latest = split;
            }
        }
        return latest;
    }


    /** Merges files from the given branch into the current branch. */
    public static void merge(String branchName) {
        Commit currentCommit = currentCommit();
        Commit branchCommit = getCommitFromBranchName(branchName);

        // get ancestor tree of c1
        Map<String, Integer> ancestors = new TreeMap<>();
        addAncestors(currentCommit, ancestors, 0);

        // find split point
        String splitID = splitPoint(ancestors, branchCommit);

        if (splitID == currentCommit.ID()) {
            System.out.println("Given branch is an ancestor of the current branch.");
        } else if (splitID == branchCommit.ID()) {
            checkoutBranch(branchName);
            System.out.println("Current branch fast-forwarded.");
        } else {
            Map<String, String> currentFiles = currentFiles();
            Commit split = getCommit(splitID);
            Map<String, String> splitFiles = commitFiles(split);
            Map<String, String> branchFiles = commitFiles(branchCommit);

            List<String> modifiedInCurrent = new ArrayList<>();
            List<String> modifiedInBranch = new ArrayList<>();
            List<String> deletedInCurrent = new ArrayList<>();
            List<String> deletedInBranch = new ArrayList<>();
            List<String> unmodifiedInCurrent = new ArrayList<>();
            List<String> unmodifiedInBranch = new ArrayList<>();
            List<String> addedInCurrent = new ArrayList<>();
            List<String> addedInBranch = new ArrayList<>();

            for (String filename : splitFiles.keySet()) {
                if (currentFiles.containsKey(filename)) {
                    if (currentFiles.get(filename).equals(splitFiles.get(filename))) {
                        unmodifiedInCurrent.add(filename);
                    } else {
                        modifiedInCurrent.add(filename);
                    }
                } else {
                    deletedInCurrent.add(filename);
                }
                if (branchFiles.containsKey(filename)) {
                    if (branchFiles.get(filename).equals(splitFiles.get(filename))) {
                        unmodifiedInBranch.add(filename);
                    } else {
                        modifiedInBranch.add(filename);
                    }
                } else {
                    deletedInBranch.add(filename);
                }
            }

            for (String filename : currentFiles.keySet()) {
                if (!splitFiles.containsKey(filename)) {
                    addedInCurrent.add(filename);
                }
            }

            for (String filename : branchFiles.keySet()) {
                if (!splitFiles.containsKey(filename)) {
                    addedInBranch.add(filename);
                }
            }

            boolean confilct = false;



            for (String filename : modifiedInBranch) {
                /* files that have been modified in the given branch since the split point,
                 * but not modified in the current branch since the split point
                 * should be changed to their versions in the given branch
                 */
                if (unmodifiedInCurrent.contains(filename)) {
                    overwrite(branchCommit, filename);
                    intoAddstage(filename, branchFiles.get(filename));
                }

                //conflict - the contents of both are changed and different from other
                else if (modifiedInCurrent.contains(filename)) {
                    if (!branchFiles.get(filename).equals(currentFiles.get(filename))) {
                        conflict(currentFiles.get(filename), branchFiles.get(filename), filename);
                        confilct = true;
                    }
                }

                //conflict - the contents of one are changed and the other file is deleted
                else if (deletedInCurrent.contains(filename)) {
                    conflict(null, branchFiles.get(filename), filename);
                    confilct = true;
                }
            }

            //conflict - the contents of one are changed and the other file is deleted
            for (String filename : modifiedInCurrent) {
                if (deletedInBranch.contains(filename)) {
                    conflict(currentFiles.get(filename), null, filename);
                    confilct = true;
                }
            }


            /*Any files that have been modified in the current branch
            but not in the given branch since the split point
            should stay as they are.
             */


            /* Any files that have been modified in both the current and given branch
            in the same way
            (i.e., both files now have the same content or were both removed)
            are left unchanged by the merge.
             */


            /* If a file was removed from both the current and given branch,
            but a file of the same name is present in the working directory,
            it is left alone and continues to be absent
            (not tracked nor staged) in the merge.
             */


            /* Any files that were not present at the split point
            and are present only in the current branch should remain as they are.
             */

            /* Any files that were not present at the split point
            and are present only in the given branch should be checked out and staged.
             */
            for (String filename : addedInBranch) {
                if (!addedInCurrent.contains(filename)) {
                    overwrite(branchCommit, filename);
                    intoAddstage(filename, branchFiles.get(filename));
                }

                /* conflict - the file was absent at the split point
                 and has different contents in the given and current branches
                 */
                 else if (addedInCurrent.contains(filename)) {
                     if (!currentFiles.get(filename).equals(branchFiles.get(filename))) {
                         conflict(currentFiles.get(filename), branchFiles.get(filename), filename);
                         confilct = true;
                     }
                }
            }


            /* Any files present at the split point,
            unmodified in the current branch,
            and absent in the given branch should be removed (and untracked).
             */
            for (String filename : deletedInBranch) {
                if (unmodifiedInCurrent.contains(filename)) {
                    rm(filename);
                }
            }


            /* Any files present at the split point,
            unmodified in the given branch,
            and absent in the current branch should remain absent.
             */


            commit("Merged " + branchName + " into " + currentBranchName() + ".", currentCommitID(), branchCommit.ID());
            if (confilct) {
                System.out.println("Encountered a merge conflict.");
            }
        }


    }

    /** Any files modified in different ways
     in the current and given branches are in conflict.

     - the contents of both are changed and different from other, or
     - the contents of one are changed and the other file is deleted, or
     - the file was absent at the split point and has different contents in the given and current branches.

     In this case, replace the contents of the conflicted file with

     <<<<<<< HEAD
     contents of file in current branch
     =======
     contents of file in given branch
     >>>>>>>
     */
    private static void conflict(String blobID1, String blobID2, String filename) {
        Blob b1 = null, b2 = null;
        if (blobID1 != null) {
            b1 = getBlob(blobID1);
        }
        if (blobID2 != null) {
            b2 = getBlob(blobID2);
        }

        File f = join(CWD, filename);
        if (!f.exists()) {
            try {
                f.createNewFile();
            } catch (IOException e) {
                System.out.println(e.getMessage());
            }
        }

        if (blobID1 != null &&blobID2 != null) {
            writeContents(f, "<<<<<<< HEAD\n", b1.content(), "=======\n", b2.content(), ">>>>>>>\n");
        } else if (blobID1 != null) {
            writeContents(f, "<<<<<<< HEAD\n", b1.content(), "=======\n", ">>>>>>>\n");
        } else {
            writeContents(f, "<<<<<<< HEAD\n", "=======\n", b2.content(), ">>>>>>>\n");
        }

        Blob b = new Blob(f);
        intoAddstage(filename, b.ID());
        addObject(b);

    }

}
