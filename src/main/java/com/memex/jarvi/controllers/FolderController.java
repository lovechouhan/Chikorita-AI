package com.memex.jarvi.controllers;

import com.memex.jarvi.Entities.User;
import com.memex.jarvi.Services.FolderWatcherService;
import com.memex.jarvi.Services.user.UserServices;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;

@RestController
@RequestMapping("/folder")
@RequiredArgsConstructor
public class FolderController {

    private final UserServices userServices;
    private final FolderWatcherService folderWatcherService;
    @PostMapping("/path")
    public ResponseEntity<?> setFolderPath(
            @RequestBody Map<String, String> request,
            Authentication authentication) {

        String folderPath = request.get("folderPath");
        System.out.println(request.get("folderPath"));

        if (folderPath == null || folderPath.isBlank()) {
            return ResponseEntity.badRequest()
                    .body("Folder path cannot be empty");
        }

        Path path = Paths.get(folderPath);

        if (!Files.exists(path)) {
            return ResponseEntity.badRequest()
                    .body("Folder does not exist");
        }

        if (!Files.isDirectory(path)) {
            return ResponseEntity.badRequest()
                    .body("Path is not a directory");
        }

        String email = authentication.getName();

        User user = userServices.findUserByEmail(email);
        if (user == null) {return ResponseEntity.status(404).body("User not found");}


        user.setFolderPath(folderPath);
        userServices.saveUser(user);

        folderWatcherService.startWatching(user);

        return ResponseEntity.ok(
                "Folder path saved successfully"
        );
    }
}