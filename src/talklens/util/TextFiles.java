package talklens.util;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.List;

/**
 * UTF-8 텍스트 파일 읽기/쓰기 도구. (8장 입출력 스트림)
 * FileInputStream(바이트 스트림) → InputStreamReader(문자 집합 지정) → BufferedReader(버퍼) 순서로 스트림을 연결한다.
 * FileReader는 운영체제 기본 문자 집합을 쓰기 때문에, 카카오톡 파일(UTF-8)을 정확히 읽으려고 문자 집합을 직접 지정했다.
 */
public final class TextFiles {
    public static final String CHARSET = "UTF-8";

    private TextFiles() {
    }

    public static ArrayList<String> readLines(File file) throws IOException {
        ArrayList<String> lines = new ArrayList<>();
        try (BufferedReader in = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), CHARSET))) {
            String line;
            while ((line = in.readLine()) != null) {
                lines.add(line);
            }
        }
        return lines;
    }

    public static void writeLines(File file, List<String> lines) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (String line : lines) {
            sb.append(line).append(System.lineSeparator());
        }
        writeString(file, sb.toString());
    }

    /**
     * 같은 폴더의 임시 파일에 먼저 다 쓴 다음 원래 파일과 바꾼다.
     * 쓰는 도중 오류가 나도 원래 파일은 그대로 남는다.
     */
    public static void writeString(File file, String text) throws IOException {
        makeParentDirectory(file);
        File temp = new File(file.getAbsoluteFile().getParentFile(), file.getName() + ".tmp");
        try (BufferedWriter out = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(temp), CHARSET))) {
            out.write(text);
        } catch (IOException e) {
            temp.delete();
            throw e;
        }
        try {
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            temp.delete();
            throw e;
        }
    }

    /** 저장할 폴더(예: data/, reports/)가 없으면 만든다. (File 클래스 활용) */
    private static void makeParentDirectory(File file) throws IOException {
        File parent = file.getAbsoluteFile().getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("폴더를 만들 수 없습니다: " + parent.getPath());
        }
    }
}
