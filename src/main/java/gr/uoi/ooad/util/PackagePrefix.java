package gr.uoi.ooad.util;

import java.util.List;

public class PackagePrefix {
    public static String strip(String name, String prefix) {
        String start = prefix + ".";
        if (name.startsWith(start)) {
            return name.substring(start.length());
        } else if (name.equals(prefix)) {
            return "";
        } else {
            return name;
        }
    }

    public static String strip(String name, List<String> prefixes) {
        String best = "";
        for (String prefix : prefixes) {
            boolean matches = !strip(name, prefix).equals(name);
            if (matches && prefix.length() > best.length()) {
                best = prefix;
            }
        }
        return strip(name, best);
    }

    public static String suggest(String folderName, String declaredPackage) {
        String end = "." + declaredPackage;
        if (folderName.endsWith(end)) {
            return folderName.substring(0, folderName.length() - end.length());
        }
        return "";
    }
}
