package io.github.darknightil.cppmerger;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.vfs.VirtualFile;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public class MergeAction extends AnAction {

    @Override
    public void actionPerformed(AnActionEvent event) {

        VirtualFile file = event.getData(CommonDataKeys.VIRTUAL_FILE);

        if (file == null || file.isDirectory() || !file.isInLocalFileSystem() ||
                !"cpp".equalsIgnoreCase(file.getExtension())) {

            Messages.showErrorDialog("Select a local .cpp file.", "CppMerger");

            return;
        }

        FileDocumentManager.getInstance().saveAllDocuments();

        try {
            Path input = Path.of(file.getPath());
            Path output = input.resolveSibling("submission.cpp");

            String code = new CppMerger().merge(input);

            Files.writeString(output, code, StandardOpenOption.CREATE_NEW);

            file.getParent().refresh(true, false);

            Messages.showInfoMessage("Created " + output, "CppMerger");

        } catch (FileAlreadyExistsException e) {
            Messages.showErrorDialog("submission.cpp already exists.", "CppMerger");

        } catch (IOException | MergeException e) {
            Messages.showErrorDialog(e.getMessage(), "CppMerger");
        }
    }
}