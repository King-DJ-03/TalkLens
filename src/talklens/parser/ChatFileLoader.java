package talklens.parser;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;

import talklens.exception.UnsupportedFormatException;
import talklens.util.TextFiles;

/** 대화 파일을 UTF-8로 읽고, 형식을 판별해 파싱까지 한 번에 처리한다. */
public class ChatFileLoader {
    private static final char BOM = '﻿';
    private static final char BROKEN_CHAR = '�'; // UTF-8로 해석할 수 없는 바이트가 바뀌는 문자
    private static final int CHECK_LINE_COUNT = 200;

    private final ParserFactory parserFactory = new ParserFactory();

    /**
     * @throws FileNotFoundException      파일이 없을 때
     * @throws UnsupportedFormatException 폴더·빈 파일·UTF-8이 아닌 파일·카카오톡 형식이 아닌 파일일 때
     * @throws IOException                그 밖의 읽기 오류
     */
    public ParseResult load(File file) throws IOException, UnsupportedFormatException {
        if (!file.exists()) {
            throw new FileNotFoundException("파일을 찾을 수 없습니다: " + file.getPath());
        }
        if (file.isDirectory()) {
            throw new UnsupportedFormatException("폴더가 아니라 대화 파일(.txt)을 선택하세요.");
        }
        if (file.length() == 0) {
            throw new UnsupportedFormatException("빈 파일입니다.");
        }

        ArrayList<String> lines = TextFiles.readLines(file);
        if (lines.isEmpty()) {
            throw new UnsupportedFormatException("빈 파일입니다.");
        }
        String first = lines.get(0);
        if (!first.isEmpty() && first.charAt(0) == BOM) {
            lines.set(0, first.substring(1)); // 메모장 등이 붙이는 BOM 제거
        }
        if (containsBrokenCharacters(lines)) {
            throw new UnsupportedFormatException(
                    "UTF-8 텍스트 파일이 아닙니다. 카카오톡에서 내보낸 원본 TXT 파일을 사용하세요.");
        }
        ChatParser parser = parserFactory.detect(lines);
        return parser.parse(lines);
    }

    /** 다른 문자 집합(MS949 등)으로 저장된 파일은 UTF-8로 읽으면 깨진 문자가 생긴다. (예제 8-3 참고) */
    private boolean containsBrokenCharacters(ArrayList<String> lines) {
        int limit = Math.min(lines.size(), CHECK_LINE_COUNT);
        for (int i = 0; i < limit; i++) {
            if (lines.get(i).indexOf(BROKEN_CHAR) >= 0) {
                return true;
            }
        }
        return false;
    }
}
