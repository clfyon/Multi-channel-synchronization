package com.ultraposer.ultraposerlogger;

import android.os.Environment;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class CsvWriter {

    private static final String CSV_FILE_PATH = Environment.getExternalStorageDirectory() + File.separator + "download" + File.separator;

    private static final String CSV_FILE__NAME_EXTENSION = ".csv";

    private static final byte[] CSV_FILE_BOM = new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

    private static final String CSV_SEPARATOR = ",";


    public static void toCsvFile(List<String> title, List<List<String>> contents, String fileName) {
        try {
            File file = createFile(fileName);

            try (FileOutputStream fos = new FileOutputStream(file);
                 OutputStreamWriter osw = new OutputStreamWriter(fos, StandardCharsets.UTF_8);
                 BufferedWriter bw = new BufferedWriter(osw)) {

                fos.write(CSV_FILE_BOM);

                writeOneLine(bw, title);
                for (List<String> oneLine : contents) {
                    writeOneLine(bw, oneLine);
                }

                bw.flush();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static File createFile(String fileName) throws IOException {
        File file = new File(fileName);
        if (!file.exists())
            file.createNewFile();
        return file;
    }

    private static void writeOneLine(BufferedWriter writer, List<String> oneLineColumns) throws IOException {
        if (writer != null && oneLineColumns != null) {
            StringBuilder oneLine = new StringBuilder();
            boolean firstColumn = true;
            for (String column : oneLineColumns) {
                if (!firstColumn) {
                    oneLine.append(CSV_SEPARATOR);
                } else {
                    firstColumn = false;
                }
                oneLine.append("\"");
                oneLine.append(column != null ? column.replace("\"", "\"\"") : "");
                oneLine.append("\"");
            }

            writer.write(oneLine.toString());
            writer.newLine();
        }
    }
}
