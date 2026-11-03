package com.memex.jarvi.Services;

import com.memex.jarvi.Entities.User;
import com.memex.jarvi.Repository.UserRepository;
import com.memex.jarvi.Services.document.DocumentService;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.*;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class FolderWatcherService {

    @Autowired
    private DocumentService documentService;

    @Autowired
    private UserRepository userRepository;

    private final Set<Long> activeWatchers =
            ConcurrentHashMap.newKeySet();


    // =========================
    // START WATCHERS ON STARTUP
    // =========================

    @PostConstruct
    public void startWatchersOnStartup() {

        for (User user : userRepository.findAll()) {

            if (user.getFolderPath() == null
                    || user.getFolderPath().isBlank()) {
                continue;
            }

            try {

                Path path = Paths.get(user.getFolderPath());

                if (Files.exists(path) && Files.isDirectory(path)) {

                    System.out.println(
                            "Starting watcher automatically for: "
                                    + user.getEmail()
                    );

                    startWatching(user);
                }

            } catch (Exception e) {

                System.err.println(
                        "Could not start watcher for user: "
                                + user.getEmail()
                                + " | Reason: "
                                + e.getMessage()
                );
            }
        }
    }


    // =========================
    // START WATCHER
    // =========================

    public void startWatching(User user) {

        if (!activeWatchers.add(user.getId())) {

            System.out.println(
                    "Watcher already running for user: "
                            + user.getEmail()
            );

            return;
        }

        Thread watcherThread =
                new Thread(
                        () -> watchFolder(user),
                        "folder-watcher-" + user.getId()
                );

        watcherThread.start();
    }


    // =========================
    // WAIT UNTIL FILE IS READY
    // =========================

    private boolean waitUntilFileIsReady(File file) {

        long previousSize = -1;
        int stableCount = 0;

        while (stableCount < 3) {

            try {

                if (!file.exists()) {
                    return false;
                }

                long currentSize =
                        Files.size(file.toPath());

                if (currentSize == previousSize
                        && currentSize > 0) {

                    stableCount++;

                } else {

                    stableCount = 0;
                }

                previousSize = currentSize;

                Thread.sleep(2000);

            } catch (Exception e) {

                return false;
            }
        }

        return true;
    }


    // =========================
    // WATCH FOLDER
    // =========================

    public void watchFolder(User user) {

        try (WatchService watchService =
                     FileSystems.getDefault().newWatchService()) {

            Path folderPath =
                    Paths.get(user.getFolderPath());

            folderPath.register(
                    watchService,
                    StandardWatchEventKinds.ENTRY_CREATE
            );

            System.out.println(
                    "Watching folder for user: "
                            + user.getEmail()
                            + " -> "
                            + user.getFolderPath()
            );


            // =========================
            // WATCH LOOP
            // =========================

            while (true) {

                WatchKey key = watchService.take();

                for (WatchEvent<?> event : key.pollEvents()) {

                    try {

                        Path fileName =
                                (Path) event.context();

                        System.out.println(
                                "New file detected: "
                                        + fileName
                        );


                        // Only PDF files
                        if (!fileName
                                .toString()
                                .toLowerCase()
                                .endsWith(".pdf")) {

                            continue;
                        }


                        File file =
                                folderPath
                                        .resolve(fileName)
                                        .toFile();


                        // =========================
                        // DUPLICATE CHECK
                        // =========================

                        if (documentService.sourceExists2(
                                fileName.toString(),
                                user)) {

                            System.out.println(
                                    "Duplicate file skipped: "
                                            + fileName
                            );

                            continue;
                        }


                        // =========================
                        // WAIT FOR FILE
                        // =========================

                        System.out.println(
                                "Waiting for file to be ready: "
                                        + fileName
                        );

                        if (!waitUntilFileIsReady(file)) {

                            System.out.println(
                                    "File is not ready: "
                                            + fileName
                            );

                            continue;
                        }


                        // =========================
                        // SECOND DUPLICATE CHECK
                        // =========================

                        if (documentService.sourceExists2(
                                fileName.toString(),
                                user)) {

                            System.out.println(
                                    "Duplicate file skipped: "
                                            + fileName
                            );

                            continue;
                        }


                        // =========================
                        // UPLOAD
                        // =========================

                        System.out.println(
                                "Uploading: "
                                        + fileName
                        );

                        documentService.uploadPdfFromFile(
                                file,
                                user
                        );

                        System.out.println(
                                "Uploaded: "
                                        + fileName
                        );


                    } catch (Exception e) {

                        // Error in ONE file should
                        // NOT stop the watcher.

                        System.err.println(
                                "Error processing file for user: "
                                        + user.getEmail()
                                        + " | Reason: "
                                        + e.getMessage()
                        );
                    }
                }


                // =========================
                // RESET WATCH KEY
                // =========================

                boolean valid = key.reset();

                if (!valid) {

                    System.err.println(
                            "Watch key is no longer valid for user: "
                                    + user.getEmail()
                    );

                    break;
                }
            }


        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            System.err.println(
                    "Folder watcher interrupted for user: "
                            + user.getEmail()
            );


        } catch (Exception e) {

            System.err.println(
                    "Folder watcher stopped for user: "
                            + user.getEmail()
                            + " | Reason: "
                            + e.getMessage()
            );


        } finally {

            // =========================
            // CLEANUP
            // =========================

            activeWatchers.remove(user.getId());

            System.out.println(
                    "Watcher removed from active watchers for: "
                            + user.getEmail()
            );
        }
    }
}