package edu.neumont.rawmilkclub.services;

import java.io.IOException;
import java.io.InputStream;

public interface ImageStorage {
    boolean exists(String storageKey);

    void save(String storageKey, InputStream data) throws IOException;

    void delete(String storageKey);
}