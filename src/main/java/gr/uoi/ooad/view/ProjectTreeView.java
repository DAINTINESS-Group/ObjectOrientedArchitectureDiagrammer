package gr.uoi.ooad.view;

import static gr.uoi.ooad.view.ProjectTreeView.FileType.PACKAGE;
import static gr.uoi.ooad.view.ProjectTreeView.FileType.SOURCE;
import static proguard.classfile.ClassConstants.CLASS_FILE_EXTENSION;
import static proguard.classfile.JavaConstants.JAVA_FILE_EXTENSION;
import static proguard.classfile.JavaTypeConstants.PACKAGE_SEPARATOR;

import gr.uoi.ooad.util.PackagePrefix;
import gr.uoi.ooad.util.ProjectKind;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
    // Two .java files can have the same name in two folders: their paths tell them apart
    private final Map<CheckBoxTreeItem<String>, Path> sourceFiles = new HashMap<>();
    private final TreeViewResizer resizer = new TreeViewResizer();
    private CheckBoxTreeItem<String> rootItem;
    private final ProjectKind projectType;

    private ObservableSet<CheckBoxTreeItem<?>> checkedItems;

    public ProjectTreeView(TreeView<String> treeView, Path sourceFolderPath) {
        this.treeView = treeView;
        this.sourceFolderPath = sourceFolderPath;
        this.projectType = ProjectKind.of(sourceFolderPath.toAbsolutePath());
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
            } else {
                name = ClassUtil.externalClassName(subtractFileExtension(relativePath));
            }

            CheckBoxTreeItem<String> treeItem = new CheckBoxTreeItem<>(name);
            parent.getChildren().add(treeItem);
            files.add(name);
            if (string.endsWith(JAVA_FILE_EXTENSION)) {
                sourceFiles.put(treeItem, path);
            }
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
            if (fileType == SOURCE && sourceFiles.containsKey(item)) {
                // A .java file goes as its path, so the diagram draws the class of this file.

                selectedFiles.add(sourceFiles.get(item).toString());
            } else if (files.contains(name)) {
                // TODO: bug in folder src.main.java  -> ends in .java so it is ignored
                if (name.endsWith(JAVA_FILE_EXTENSION)) {
                    name = subtractFileExtension(name);
                }

                selectedFiles.add(name);
            }
        }

        if (fileType == PACKAGE && projectType == ProjectKind.SOURCE_FILE) {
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

    public enum FileType {
        SOURCE,
        PACKAGE
    }
}
