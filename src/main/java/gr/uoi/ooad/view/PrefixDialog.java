package gr.uoi.ooad.view;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;

public class PrefixDialog {

    private PrefixDialog() {
        throw new UnsupportedOperationException("Not to be instantiated");
    }

    public static List<String> choose(List<String> suggested) {
        List<String> chosen = new ArrayList<>();
        if (suggested.isEmpty()) {
            return chosen;
        }

        VBox box = new VBox(8);
        List<CheckBox> checkBoxes = new ArrayList<>();
        for (String prefix : suggested) {
            CheckBox checkBox = new CheckBox(prefix);
            checkBox.setSelected(true);
            checkBoxes.add(checkBox);
            box.getChildren().add(checkBox);
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Source folders");
        dialog.setHeaderText("Hide these folders from the package names?");
        dialog.getDialogPane().setContent(new ScrollPane(box));
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        Optional<ButtonType> answer = dialog.showAndWait();
        if (answer.isPresent() && answer.get() == ButtonType.OK) {
            for (CheckBox checkBox : checkBoxes) {
                if (checkBox.isSelected()) {
                    chosen.add(checkBox.getText());
                }
            }
        }
        return chosen;
    }
}
