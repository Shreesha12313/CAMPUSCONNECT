
package service;

import model.Complaint;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class FileStorageService {

    private static final String FILE_NAME = "complaints.dat";

    public void saveComplaints(List<Complaint> complaints) {
        try (ObjectOutputStream output =
                new ObjectOutputStream(new FileOutputStream(FILE_NAME))) {

            output.writeObject(new ArrayList<>(complaints));
            System.out.println("Complaints saved successfully!");

        } catch (IOException e) {
            System.out.println("Error saving complaints: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    public List<Complaint> loadComplaints() {

        File file = new File(FILE_NAME);

        if (!file.exists()) {
            return new ArrayList<>();
        }

        try (ObjectInputStream input =
                new ObjectInputStream(new FileInputStream(FILE_NAME))) {

            return (List<Complaint>) input.readObject();

        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Error loading complaints: " + e.getMessage());
            return new ArrayList<>();
        }
    }
}
