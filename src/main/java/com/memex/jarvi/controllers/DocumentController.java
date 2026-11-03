package com.memex.jarvi.controllers;

import com.memex.jarvi.Entities.StoredDocument;
import com.memex.jarvi.Entities.User;
import com.memex.jarvi.Services.document.DocumentService;
import com.memex.jarvi.Services.user.UserServices;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
public class DocumentController {

    @Autowired
    private DocumentService documentService;

    @Autowired
   private UserServices userServices;


    @PostMapping("/upload-pdf")
    public String uploadPdf(@RequestParam("file") MultipartFile[] files, Authentication authentication)  {
       System.out.println(files.length);
        int uploaded = 0;
        int skipped = 0;

        String email = authentication.getName();
        User user = userServices.findUserByEmail(email);



        for (MultipartFile file : files) {

            if (file.isEmpty()) continue;

            String fileName = file.getOriginalFilename();

//            if (documentService.sourceExists(fileName)) {
//                skipped++;
//                continue;
//            }

            documentService.uploadPdf(file, user);
            uploaded++;
        }

        return uploaded + " uploaded, " + skipped + " skipped.";
    }

    @GetMapping("/clear-docs")
    public String clearDocs(Authentication authentication) {

        String email = authentication.getName();

        User user = userServices.findUserByEmail(email);

        documentService.clearDocs(user.getId());

        return "All your documents cleared successfully.";
    }

    @GetMapping("/sources")
    public List<String> sources(Authentication authentication) {

        String email = authentication.getName();

        User user = userServices.findUserByEmail(email);

        Long userId = user.getId();

        return documentService.getSources(userId);
    }

    // Get complete document list for the logged-in user
    @GetMapping("/documents/list")
    public List<Map<String, Object>> getDocuments(
            Authentication authentication
    ) {

        String email = authentication.getName();

        User user = userServices.findUserByEmail(email);

        return documentService.getDocuments(user.getId());
    }



    @DeleteMapping("/documents")
    public String deleteFile(@RequestParam String fileName,Authentication authentication) {
        String email = authentication.getName();
        User user = userServices.findUserByEmail(email);
        documentService.deleteBySourceAndUser(fileName, user);
        return fileName + " deleted successfully.";
    }

    @GetMapping("/stats")
    public Object stats(Authentication authentication) {

        String email = authentication.getName();

        User user = userServices.findUserByEmail(email);

        return documentService.getStats(user.getId());
    }


}
