package com.teamdesk.service;

import com.teamdesk.exception.ValidationException;
import com.teamdesk.model.Attachment;

import java.io.File;
import java.io.IOException;
import java.net.URLConnection;
import java.nio.file.Files;

/** Reads a file from disk into an Attachment, checking the size limit. */
final class FileReader {

    private FileReader() {
    }

    static Attachment read(File file, int uploadedBy) throws ValidationException, IOException {
        if (file == null || !file.isFile()) {
            throw new ValidationException("Choose a file.");
        }
        if (file.length() > Attachment.MAX_SIZE_BYTES) {
            throw new ValidationException("The file is too big. The limit is "
                    + Attachment.readableSize(Attachment.MAX_SIZE_BYTES) + ".");
        }
        Attachment a = new Attachment();
        a.setFileName(file.getName());
        a.setContentType(URLConnection.guessContentTypeFromName(file.getName()));
        a.setData(Files.readAllBytes(file.toPath()));
        a.setSizeBytes(a.getData().length);
        a.setUploadedBy(uploadedBy);
        return a;
    }
}
