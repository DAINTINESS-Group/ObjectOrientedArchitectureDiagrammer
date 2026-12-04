package gr.uoi.ooad.view;

import static gr.uoi.ooad.view.ProjectTreeView.FileType.PACKAGE;
import static proguard.classfile.ClassConstants.CLASS_FILE_EXTENSION;
import static proguard.classfile.JavaConstants.JAVA_FILE_EXTENSION;
import static proguard.classfile.JavaTypeConstants.PACKAGE_SEPARATOR;

import gr.uoi.ooad.util.PackagePrefix;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.collections.ObservableSet;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBoxTreeItem;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.control.cell.CheckBoxTreeCell;
import javafx.util.StringConverter;
import proguard.classfile.util.ClassUtil;
import proguard.io.ClassPathEntry;

public class ProjectTreeView {
    @FXML TreeView<String> treeView;

    private final Path sourceFolderPath;

    private final List<String> folderFiles = new ArrayList<>();
    private final List<String> files = new ArrayList<>();
    private final TreeViewResizer resizer = new TreeViewResizer();
    private CheckBoxTreeItem<String> rootItem;
    private ProjectType projectType;

    private ObservableSet<CheckBoxTreeItem<?>> checkedItems;

    public ProjectTreeView(TreeView<String> treeView, Path sourceFolderPath) {
        this.treeView = treeView;
        this.sourceFolderPath = sourceFolderPath;
    }

    public void createTreeView() {
        rootItem = new CheckBoxTreeItem<>(sourceFolderPath.getFileName().toString());
        treeView.setShowRoot(true);
        String rootName = rootItem.getValue();
        treeView.setCellFactory(
                CheckBoxTreeCell.forTreeView(
                        item -> ((CheckBoxTreeItem<String>) item).selectedProperty(),
                        new StringConverter<TreeItem<String>>() {
                            @Override
                            public String toString(TreeItem<String> item) {
                                if (item == rootItem) {
                                    return item.getValue();
                                }
                                String fullName = rootName + "." + item.getValue();
                                String shown = PackagePrefix.display(fullName);
                                if (shown.equals(fullName)) {
                                    return item.getValue();
                                }
                                return shown;
                            }

                            @Override
                            public TreeItem<String> fromString(String text) {
                                return null;
                            }
                        }));
        resizer.makeResizable(treeView);
        try (DirectoryStream<Path> folderStream = Files.newDirectoryStream(sourceFolderPath)) {
            for (Path path : folderStream) {
                createTree(path, rootItem);
            }
            treeView.setRoot(rootItem);
        } catch (IOException e) {
            throw new RuntimeException();
        }
    }

    // TODO: We should initialize the project tree structure more cleanly.
    private void createTree(Path path, CheckBoxTreeItem<String> parent) {
        String relativePath = sourceFolderPath.relativize(path).toString();
        if (Files.isDirectory(path)) {
            String externalName = ClassUtil.externalClassName(relativePath);
            folderFiles.add(externalName);
            CheckBoxTreeItem<String> treeItem = new CheckBoxTreeItem<>(externalName);
            parent.getChildren().add(treeItem);

            try (DirectoryStream<Path> filesStream = Files.newDirectoryStream(path)) {
                for (Path subPath : filesStream) {
                    createTree(subPath, treeItem);
                }
            } catch (IOException e) {
                throw new RuntimeException();
            }
        } else if (isSupported(path)) {
            String string = path.toAbsolutePath().toString();
            String name;
            if (string.endsWith(JAVA_FILE_EXTENSION)) {
                name = path.getFileName().toString();
                projectType = ProjectType.SOURCE_FILE;
            } else {
                name = ClassUtil.externalClassName(subtractFileExtension(relativePath));
                projectType = ProjectType.CLASS_FILE;
            }

            parent.getChildren().add(new CheckBoxTreeItem<>(name));
            files.add(name);
        }
    }

    private static boolean isSupported(Path path) {
        String string = path.toAbsolutePath().toString();
        return string.endsWith(JAVA_FILE_EXTENSION)
                || string.endsWith(CLASS_FILE_EXTENSION)
                || isEntrySupported(path);
    }

    private static boolean isEntrySupported(Path path) {
        ClassPathEntry entry = new ClassPathEntry(path.toFile(), false);
        return entry.isJar()
                || entry.isAar()
                || entry.isApk()
                || entry.isDex()
                || entry.isZip()
                || entry.isAab()
                || entry.isEar()
                || entry.isJmod()
                || entry.isWar();
    }

    public List<String> getSelectedFiles(FileType fileType) {
        List<String> files = fileType == PACKAGE ? folderFiles : this.files;

        List<String> selectedFiles = new ArrayList<>();
        for (CheckBoxTreeItem<?> item : checkedItems) {
            String name = (String) item.getValue();
            if (files.contains(name)) {
                if (name.endsWith(JAVA_FILE_EXTENSION)) {
                    name = subtractFileExtension(name);
                }

                selectedFiles.add(name);
            }
        }

        if (fileType == PACKAGE && projectType == ProjectType.SOURCE_FILE) {
            return selectedFiles.stream()
                    .map(it -> sourceFolderPath.getFileName().toString() + PACKAGE_SEPARATOR + it)
                    .toList();
        }

        return selectedFiles;
    }

    public void setCheckedItems(CheckBoxTreeItem<?> rootItem) {
        checkedItems = FXCollections.observableSet();
        findCheckedItems(rootItem);
    }

    private void findCheckedItems(CheckBoxTreeItem<?> item) {
        if (item.isSelected()) {
            checkedItems.add(item);
        }
        for (TreeItem<?> child : item.getChildren()) {
            findCheckedItems((CheckBoxTreeItem<?>) child);
        }
    }

    private static String subtractFileExtension(String s) {
        return s.substring(0, s.lastIndexOf(PACKAGE_SEPARATOR));
    }

    public CheckBoxTreeItem<String> getRootItem() {
        return rootItem;
    }

    public Path getSourceFolderPath() {
        return sourceFolderPath;
    }

    enum ProjectType {
        CLASS_FILE,
        SOURCE_FILE
    }

    public enum FileType {
        SOURCE,
        PACKAGE
    }
}
