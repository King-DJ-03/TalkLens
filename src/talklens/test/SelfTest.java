package talklens.test;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import talklens.analyzer.ConversationFlow;
import talklens.analyzer.ConversationFlowAnalyzer;
import talklens.analyzer.FrequencyCounter;
import talklens.analyzer.ParticipantAnalyzer;
import talklens.analyzer.ParticipantStat;
import talklens.analyzer.TimeActivity;
import talklens.analyzer.TimeActivityAnalyzer;
import talklens.analyzer.Tokenizer;
import talklens.analyzer.WordFrequencyAnalyzer;
import talklens.analyzer.award.AwardAnalyzer;
import talklens.analyzer.award.AwardResult;
import talklens.exception.DataNotFoundException;
import talklens.exception.InvalidInputException;
import talklens.exception.UnsupportedFormatException;
import talklens.model.Bookmark;
import talklens.model.ChatRoom;
import talklens.model.Message;
import talklens.model.MessageType;
import talklens.parser.ChatFileLoader;
import talklens.parser.ParseResult;
import talklens.search.SearchEngine;
import talklens.search.SearchQuery;
import talklens.service.BookmarkManager;
import talklens.service.SettingsManager;
import talklens.storage.BookmarkRepository;
import talklens.storage.ReportExporter;
import talklens.storage.SettingsRepository;
import talklens.util.CsvUtil;
import talklens.util.TextFiles;

/**
 * 자동 테스트. JUnit 같은 외부 라이브러리 없이, 기대값과 실제값을 비교해서 PASS/FAIL을 출력한다.
 * 실행: java -cp out talklens.test.SelfTest   (프로젝트 폴더에서 실행해야 sample 파일을 찾는다)
 * 실패가 하나라도 있으면 종료 코드 1로 끝난다.
 */
public class SelfTest {
    private static int passed;
    private static int failed;
    private static final ArrayList<String> failures = new ArrayList<>();

    public static void main(String[] args) {
        File tempDir = makeTempDir();
        runGroup("1. 파일 읽기와 해석", new Runnable() { public void run() { testParsing(tempDir); } });
        runGroup("2. 파일 읽기 예외 처리", new Runnable() { public void run() { testLoadErrors(tempDir); } });
        runGroup("3. 단어 분석", new Runnable() { public void run() { testWords(); } });
        runGroup("4. 시간·대화 흐름·참여자 분석", new Runnable() { public void run() { testActivity(); } });
        runGroup("5. 어워드", new Runnable() { public void run() { testAwards(); } });
        runGroup("6. 검색 조건 검증", new Runnable() { public void run() { testSearch(); } });
        runGroup("7. CSV 저장 형식", new Runnable() { public void run() { testCsv(); } });
        runGroup("8. 북마크 CRUD와 저장", new Runnable() { public void run() { testBookmarks(tempDir); } });
        runGroup("9. 불용어·별명 설정과 저장", new Runnable() { public void run() { testSettings(tempDir); } });
        runGroup("10. 보고서와 익명 처리", new Runnable() { public void run() { testReport(tempDir); } });
        deleteRecursively(tempDir);

        System.out.println();
        System.out.println("==============================");
        System.out.println("통과 " + passed + "개, 실패 " + failed + "개");
        for (String f : failures) {
            System.out.println("  실패: " + f);
        }
        System.exit(failed == 0 ? 0 : 1);
    }

    // ------------------------------------------------------------------ 테스트 그룹

    private static void testParsing(File tempDir) {
        ParseResult result = load(new File("sample/sample_chat.txt"));
        ChatRoom room = result.getRoom();
        check("대화방 이름", "컴공 스터디", room.getName());
        check("메시지 수 23개", 23, room.getMessageCount());
        check("참여자 4명", 4, room.getParticipants().size());
        check("입장/퇴장 안내 2줄", 2, result.getSystemLineCount());
        check("삭제 안내 1줄", 1, result.getDeletedNoticeCount());
        check("해석 실패 0줄", 0, result.getFailedLineNumbers().size());
        check("형식 이름", "PC", result.getFormatName());

        Message first = room.getMessages().get(0);
        check("오전 12:05 → 00:05", LocalDateTime.of(2026, 12, 1, 0, 5), first.getTime());
        boolean noonFound = false;
        boolean multiLineFound = false;
        boolean photoFound = false;
        for (Message m : room.getMessages()) {
            if (m.getTime().getHour() == 12 && m.getTime().getMinute() == 30) {
                noonFound = true; // 오후 12:30 → 12:30 (24:30이 아님)
            }
            if (m.getSender().equals("지은") && m.getContent().contains("\n")) {
                multiLineFound = m.getContent().split("\n").length == 3;
            }
            if (m.getContent().equals("사진 3장")) {
                photoFound = m.getType() == MessageType.PHOTO && m.getPhotoCount() == 3;
            }
        }
        check("오후 12:30 → 12:30", true, noonFound);
        check("여러 줄 메시지를 한 메시지로 합침 (3줄)", true, multiLineFound);
        check("'사진 3장' → 사진 3장으로 계산", true, photoFound);

        ParseResult early = load(new File("sample/starts_without_date.txt"));
        check("날짜선 전 메시지는 실패 줄로 보고 [1, 2]", "[1, 2]", early.getFailedLineNumbers().toString());
        check("날짜선 뒤 메시지 2개는 정상", 2, early.getRoom().getMessageCount());

        File bom = new File(tempDir, "bom.txt");
        try {
            ArrayList<String> lines = TextFiles.readLines(new File("sample/sample_chat.txt"));
            lines.set(0, "﻿" + lines.get(0));
            TextFiles.writeLines(bom, lines);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        check("BOM이 붙은 파일도 읽음", 23, load(bom).getRoom().getMessageCount());

        // 잘못된 날짜 줄(2월 30일) 뒤의 메시지가 앞 날짜(2월 28일)로 들어가던 문제
        File badDate = new File(tempDir, "bad_date.txt");
        try {
            TextFiles.writeLines(badDate, java.util.Arrays.asList(
                    "날짜 테스트 님과 카카오톡 대화", "저장한 날짜 : 2026-03-01 10:00:00", "",
                    "--------------- 2026년 2월 28일 토요일 ---------------",
                    "[가] [오전 10:00] 정상 메시지",
                    "--------------- 2026년 2월 30일 월요일 ---------------",
                    "[나] [오전 11:00] 날짜가 잘못된 구간의 메시지",
                    "--------------- 2026년 3월 1일 일요일 ---------------",
                    "[다] [오전 9:00] 다시 정상"));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        ParseResult bad = load(badDate);
        check("잘못된 날짜 줄 뒤 메시지는 앞 날짜로 넣지 않고 실패 줄로 보고 [6, 7]", "[6, 7]", bad.getFailedLineNumbers().toString());

        expectThrows("Message 보낸 사람 null → 예외", IllegalArgumentException.class, new Action() {
            public void run() {
                new Message(LocalDateTime.now(), null, "내용");
            }
        });
    }

    private static void testLoadErrors(File tempDir) {
        final ChatFileLoader loader = new ChatFileLoader();
        expectThrows("없는 파일 → FileNotFoundException", FileNotFoundException.class, new Action() {
            public void run() throws Exception {
                loader.load(new File("sample/없는_파일.txt"));
            }
        });
        expectThrows("카톡 대화가 아닌 파일 → UnsupportedFormatException", UnsupportedFormatException.class, new Action() {
            public void run() throws Exception {
                loader.load(new File("sample/not_a_chat.txt"));
            }
        });
        final File empty = new File(tempDir, "empty.txt");
        writeBytes(empty, new byte[0]);
        expectThrows("빈 파일 → UnsupportedFormatException", UnsupportedFormatException.class, new Action() {
            public void run() throws Exception {
                loader.load(empty);
            }
        });
        expectThrows("폴더를 열면 → UnsupportedFormatException", UnsupportedFormatException.class, new Action() {
            public void run() throws Exception {
                loader.load(new File("sample"));
            }
        });
        final File ms949 = new File(tempDir, "ms949.txt");
        try {
            writeBytes(ms949, "--------------- 2026년 12월 7일 월요일 ---------------\n[민수] [오후 3:04] 안녕\n".getBytes("MS949"));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        expectThrows("UTF-8이 아닌 파일 → UnsupportedFormatException", UnsupportedFormatException.class, new Action() {
            public void run() throws Exception {
                loader.load(ms949);
            }
        });
    }

    private static void testWords() {
        Tokenizer tokenizer = new Tokenizer();
        ArrayList<String> words = tokenizer.tokenize("가자가자ㅋㅋㅋㅋ 도서관에서 회의를 하자! https://a.com 123 a");
        check("붙은 ㅋ 떼기", true, words.contains("가자가자") && words.contains("ㅋㅋ"));
        check("조사 떼기: 도서관에서 → 도서관", true, words.contains("도서관") && !words.contains("도서관에서"));
        check("조사 떼기: 회의를 → 회의", true, words.contains("회의"));
        check("링크·숫자·한 글자 제외", false, words.contains("https://a.com") || words.contains("123") || words.contains("a"));

        FrequencyCounter<String> counter = new FrequencyCounter<>();
        counter.add("나");
        counter.add("가", 3);
        counter.add("다", 3);
        List<FrequencyCounter.Entry<String>> top = counter.top(2);
        check("빈도 정렬: 많은 순, 같으면 가나다순", "가=3, 다=3", top.get(0).getKey() + "=" + top.get(0).getCount()
                + ", " + top.get(1).getKey() + "=" + top.get(1).getCount());
        check("전체 합계", 7, counter.getTotal());

        ChatRoom room = sampleRoom();
        HashSet<String> stop = new HashSet<>();
        FrequencyCounter<String> all = new WordFrequencyAnalyzer(tokenizer, stop, null).analyze(room);
        stop.add("과제");
        FrequencyCounter<String> filtered = new WordFrequencyAnalyzer(tokenizer, stop, null).analyze(room);
        check("불용어는 순위에서 빠짐", true, all.get("과제") > 0 && filtered.get("과제") == 0);
        FrequencyCounter<String> onlyMinsu = new WordFrequencyAnalyzer(tokenizer, new HashSet<String>(), "민수").analyze(room);
        check("사람별 단어: 다른 사람 단어는 안 셈", true, onlyMinsu.getTotal() < all.getTotal());
    }

    private static void testActivity() {
        ChatRoom room = sampleRoom();
        TimeActivity activity = new TimeActivityAnalyzer().analyze(room);
        int hourSum = 0;
        int daySum = 0;
        for (int h = 0; h < 24; h++) {
            hourSum += activity.getHourCount(h);
        }
        for (int d = 0; d < 7; d++) {
            daySum += activity.getWeekdayCount(d);
        }
        check("시간대별 합 = 메시지 수", room.getMessageCount(), hourSum);
        check("요일별 합 = 메시지 수", room.getMessageCount(), daySum);
        check("빈 대화방의 가장 활발한 요일 = -1", -1, new TimeActivityAnalyzer().analyze(new ChatRoom("빈 방")).getPeakWeekday());

        ArrayList<ParticipantStat> stats = new ParticipantAnalyzer().analyze(room);
        double share = 0;
        int count = 0;
        for (ParticipantStat s : stats) {
            share += s.getShare();
            count += s.getMessageCount();
        }
        check("참여자 메시지 합 = 전체", room.getMessageCount(), count);
        check("참여자 비율 합 = 100%", true, Math.abs(share - 1.0) < 1e-9);
        check("메시지 많은 순 정렬", true, stats.get(0).getMessageCount() >= stats.get(stats.size() - 1).getMessageCount());

        ChatRoom small = new ChatRoom("테스트");
        small.addMessage(new Message(LocalDateTime.of(2026, 12, 1, 10, 0), "A", "안녕"));
        small.addMessage(new Message(LocalDateTime.of(2026, 12, 1, 10, 2), "B", "응"));
        small.addMessage(new Message(LocalDateTime.of(2026, 12, 1, 10, 3), "B", "뭐해"));
        small.addMessage(new Message(LocalDateTime.of(2026, 12, 1, 12, 0), "B", "점심?"));
        small.addMessage(new Message(LocalDateTime.of(2026, 12, 1, 12, 4), "A", "좋아"));
        ConversationFlow flow = new ConversationFlowAnalyzer(30).analyze(small);
        check("30분 넘게 비면 새 대화 → 대화 2개", 2, flow.getConversationCount());
        check("대화 시작: A 1번, B 1번", "1,1", flow.getStarters().get("A") + "," + flow.getStarters().get("B"));
        check("B의 평균 답장 시간 2분", 2.0, flow.getAverageReplyMinutes("B"));
        check("A의 평균 답장 시간 4분", 4.0, flow.getAverageReplyMinutes("A"));
        expectThrows("공백 기준 0분 → 예외", IllegalArgumentException.class, new Action() {
            public void run() {
                new ConversationFlowAnalyzer(0);
            }
        });
    }

    private static void testAwards() {
        ChatRoom room = new ChatRoom("어워드");
        room.addMessage(new Message(LocalDateTime.of(2026, 12, 1, 2, 0), "올빼미", "아직 안 잤어"));
        room.addMessage(new Message(LocalDateTime.of(2026, 12, 1, 9, 0), "웃음", "ㅋㅋㅋㅋㅋㅋ"));
        room.addMessage(new Message(LocalDateTime.of(2026, 12, 1, 9, 1), "사진가", "사진 5장"));
        room.addMessage(new Message(LocalDateTime.of(2026, 12, 1, 9, 2), "웃음", "https://example.com"));
        Map<String, String> winners = new HashMap<>();
        for (AwardResult r : new AwardAnalyzer().analyze(room)) {
            winners.put(r.getAward().getTitle(), r.hasWinner() ? r.getWinner() : "-");
        }
        check("새벽 요정 = 새벽 2시에 말한 사람", "올빼미", winners.get("새벽 요정"));
        check("ㅋㅋ 장인", "웃음", winners.get("ㅋㅋ 장인"));
        check("사진 작가 (사진 5장)", "사진가", winners.get("사진 작가"));
        check("정보통 (링크)", "웃음", winners.get("정보통"));
        check("답장 3번 미만이면 답장 번개 없음", "-", winners.get("답장 번개"));
        check("상 7개를 모두 계산", 7, winners.size());

        // 답장 시간: 나 1.5분, 가 2분. 분 단위로 반올림하면 둘 다 2분이라 이름순으로 '가'가 받던 버그
        ChatRoom quick = new ChatRoom("답장");
        int[] gaps = {0, 1, 2, 2, 2, 1, 2, 2};
        LocalDateTime t = LocalDateTime.of(2026, 12, 2, 10, 0);
        for (int i = 0; i < gaps.length; i++) {
            t = t.plusMinutes(gaps[i]);
            quick.addMessage(new Message(t, i % 2 == 0 ? "가" : "나", "메시지 " + i));
        }
        String fastest = "-";
        for (AwardResult r : new AwardAnalyzer().analyze(quick)) {
            if (r.getAward().getTitle().equals("답장 번개") && r.hasWinner()) {
                fastest = r.getWinner();
            }
        }
        check("답장 번개는 초 단위로 비교 (1.5분 < 2분)", "나", fastest);
    }

    private static void testSearch() {
        expectThrows("조건이 모두 비면 → InvalidInputException", InvalidInputException.class, new Action() {
            public void run() throws Exception {
                new SearchQuery("  ", null, null, null);
            }
        });
        expectThrows("없는 날짜 2026-02-30 → 예외", InvalidInputException.class, new Action() {
            public void run() throws Exception {
                SearchQuery.parseDate("2026-02-30", "시작 날짜");
            }
        });
        expectThrows("형식이 틀린 날짜 2026/12/01 → 예외", InvalidInputException.class, new Action() {
            public void run() throws Exception {
                SearchQuery.parseDate("2026/12/01", "시작 날짜");
            }
        });
        expectThrows("시작 날짜가 끝 날짜보다 뒤 → 예외", InvalidInputException.class, new Action() {
            public void run() throws Exception {
                new SearchQuery("", null, LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 1));
            }
        });
        try {
            check("빈 날짜 → null (조건 없음)", null, SearchQuery.parseDate(" ", "끝 날짜"));
            ChatRoom room = sampleRoom();
            SearchEngine engine = new SearchEngine();
            ArrayList<Message> byWord = engine.search(room, new SearchQuery("자바", null, null, null));
            check("키워드 검색 결과가 있음", true, !byWord.isEmpty());
            boolean allContain = true;
            for (Message m : byWord) {
                allContain &= m.getContent().contains("자바");
            }
            check("검색 결과는 모두 키워드를 포함", true, allContain);
            ArrayList<Message> upper = engine.search(room, new SearchQuery("HTTPS", null, null, null));
            ArrayList<Message> lower = engine.search(room, new SearchQuery("https", null, null, null));
            check("대소문자 구분 없음", lower.size(), upper.size());
            ArrayList<Message> oneDay = engine.search(room, new SearchQuery("", null, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1)));
            boolean sameDay = !oneDay.isEmpty();
            for (Message m : oneDay) {
                sameDay &= m.getTime().toLocalDate().equals(LocalDate.of(2026, 12, 1));
            }
            check("날짜 범위 검색", true, sameDay);
            ArrayList<Message> context = engine.context(room, room.getMessages().get(0), 2);
            check("첫 메시지의 앞뒤 2개 → 3개 (앞은 없음)", 3, context.size());
        } catch (InvalidInputException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void testCsv() {
        String[] fields = {"보통", "쉼표, 포함", "따옴표 \"포함\"", "줄\n바꿈", "역슬래시 \\n 글자", ""};
        ArrayList<String> parsed = CsvUtil.parseLine(CsvUtil.toLine(fields));
        check("CSV 저장 후 읽으면 원래 값", java.util.Arrays.asList(fields).toString(), parsed.toString());
        check("CSV 한 줄에 줄바꿈이 없음", false, CsvUtil.toLine(fields).contains("\n"));
    }

    private static void testBookmarks(File tempDir) {
        File csv = new File(tempDir, "bookmarks.csv");
        try {
            BookmarkManager manager = new BookmarkManager(new BookmarkRepository(csv));
            manager.load();
            check("처음엔 북마크 0개 (파일 없음)", 0, manager.size());
            final Message m1 = new Message(LocalDateTime.of(2026, 12, 1, 10, 0), "민수", "과제, \"마감\"은 금요일\n잊지 마");
            Message m2 = new Message(LocalDateTime.of(2026, 12, 2, 11, 0), "지은", "ㅋㅋ");
            final BookmarkManager mgr = manager;
            Bookmark b1 = manager.add("스터디", m1, "과제", "중요");
            manager.add("스터디", m2, "  ", "");
            check("Create: 2개 추가", 2, manager.size());
            check("태그를 비우면 기본 태그", BookmarkManager.DEFAULT_TAG, manager.find(2).getTag());
            expectThrows("같은 메시지 중복 북마크 → 예외", InvalidInputException.class, new Action() {
                public void run() throws Exception {
                    mgr.add("스터디", m1, "기타", "");
                }
            });
            expectThrows("태그 21자 → 예외", InvalidInputException.class, new Action() {
                public void run() throws Exception {
                    mgr.add("스터디", new Message(LocalDateTime.now(), "A", "x"), "가나다라마바사아자차카타파하가나다라마바사", "");
                }
            });
            manager.update(b1.getId(), "시험", "수정된 메모");
            check("Update: 태그·메모 수정", "시험/수정된 메모", manager.find(b1.getId()).getTag() + "/" + manager.find(b1.getId()).getMemo());
            check("태그 목록 정렬", "[기타, 시험]", manager.getTags().toString());
            check("태그로 거르기", 1, manager.getByTag("시험").size());

            BookmarkManager reopened = new BookmarkManager(new BookmarkRepository(csv));
            reopened.load();
            check("다시 켜도 그대로 (파일 저장)", 2, reopened.size());
            check("쉼표·따옴표·줄바꿈 내용 보존", m1.getContent(), reopened.find(b1.getId()).getContent());

            manager.delete(b1.getId());
            check("Delete: 1개 남음", 1, manager.size());
            expectThrows("없는 번호 찾기 → DataNotFoundException", DataNotFoundException.class, new Action() {
                public void run() throws Exception {
                    mgr.find(999);
                }
            });
            expectThrows("없는 번호 삭제 → DataNotFoundException", DataNotFoundException.class, new Action() {
                public void run() throws Exception {
                    mgr.delete(999);
                }
            });
            Bookmark b3 = manager.add("스터디", m1, "과제", "");
            check("삭제 후 번호를 다시 쓰지 않음", true, b3.getId() > b1.getId());

            ArrayList<String> lines = TextFiles.readLines(csv);
            lines.add("망가진,줄");
            lines.add("7,스터디,민수,날짜아님,내용,태그,메모,2026-12-07");
            TextFiles.writeLines(csv, lines);
            BookmarkManager broken = new BookmarkManager(new BookmarkRepository(csv));
            broken.load();
            check("망가진 줄 2개는 건너뛰고 나머지는 읽음", 2, broken.size());
            check("건너뛴 줄은 경고로 알려줌", 2, broken.getWarnings().size());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static void testSettings(File tempDir) {
        File dir = new File(tempDir, "settings");
        try {
            final SettingsManager settings = new SettingsManager(new SettingsRepository(dir));
            settings.load();
            settings.addStopword(" 그냥 ");
            check("불용어 추가 (공백 제거)", true, settings.getStopwords().contains("그냥"));
            expectThrows("불용어 중복 → 예외", InvalidInputException.class, new Action() {
                public void run() throws Exception {
                    settings.addStopword("그냥");
                }
            });
            expectThrows("띄어쓰기 있는 불용어 → 예외", InvalidInputException.class, new Action() {
                public void run() throws Exception {
                    settings.addStopword("그냥 그래");
                }
            });
            settings.addAlias("민수(폰)", "민수");
            expectThrows("자기 자신으로 병합 → 예외", InvalidInputException.class, new Action() {
                public void run() throws Exception {
                    settings.addAlias("지은", "지은");
                }
            });
            expectThrows("연쇄 병합(민수 → 철수) → 예외", InvalidInputException.class, new Action() {
                public void run() throws Exception {
                    settings.addAlias("민수", "철수");
                }
            });
            expectThrows("없는 불용어 삭제 → DataNotFoundException", DataNotFoundException.class, new Action() {
                public void run() throws Exception {
                    settings.removeStopword("없는단어");
                }
            });

            SettingsManager reopened = new SettingsManager(new SettingsRepository(dir));
            reopened.load();
            check("다시 켜도 불용어 유지", true, reopened.getStopwords().contains("그냥"));
            check("다시 켜도 별명 유지", "민수", reopened.getAliases().get("민수(폰)"));

            ChatRoom room = new ChatRoom("별명");
            room.addMessage(new Message(LocalDateTime.of(2026, 12, 1, 10, 0), "민수", "안녕"));
            room.addMessage(new Message(LocalDateTime.of(2026, 12, 1, 10, 1), "민수(폰)", "폰으로 보냄"));
            ChatRoom merged = room.withAliases(reopened.getAliases());
            check("별명 병합: 2명 → 1명", 1, merged.getParticipants().size());
            check("원래 대화방은 그대로", 2, room.getParticipants().size());

            settings.removeAlias("민수(폰)");
            check("별명 삭제", true, settings.getAliases().isEmpty());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static void testReport(File tempDir) {
        ChatRoom room = sampleRoom();
        ReportExporter exporter = new ReportExporter();
        String normal = exporter.build(room, new HashSet<String>(), false);
        String anonymous = exporter.build(room, new HashSet<String>(), true);
        check("일반 보고서에는 이름이 있음", true, normal.contains("민수"));
        boolean hidden = true;
        for (String name : room.getParticipants()) {
            hidden &= !anonymous.contains(name);
        }
        check("익명 보고서에는 실제 이름이 없음", true, hidden);
        check("익명 보고서는 '참여자 A'로 표시", true, anonymous.contains("참여자 A"));

        // 별명으로 합쳐진 원래 이름("철수")과 "민수(폰)"의 "민수"도 단어 순위에서 가려야 한다
        ChatRoom aliasRoom = new ChatRoom("별명");
        LocalDateTime t0 = LocalDateTime.of(2026, 12, 3, 20, 0);
        for (int i = 0; i < 3; i++) {
            aliasRoom.addMessage(new Message(t0.plusMinutes(i), "민수", "철수 형이 그러는데 내일 철수 온대"));
            aliasRoom.addMessage(new Message(t0.plusMinutes(i), "영희(폰)", "영희 지금 도착"));
        }
        HashSet<String> others = new HashSet<>(java.util.Arrays.asList("철수", "민수"));
        String hiddenAlias = exporter.build(aliasRoom, new HashSet<String>(), true, others);
        check("익명 보고서: 별명 · 폰 이름까지 단어 순위에서 가림", false,
                hiddenAlias.contains("철수") || hiddenAlias.contains("영희") || hiddenAlias.contains("민수"));
        try {
            File target = new File(tempDir, "reports/report.txt");
            exporter.export(room, new HashSet<String>(), target, false);
            check("보고서 파일 저장 (폴더도 만듦)", true, target.isFile() && target.length() > 0);
            check("저장한 보고서를 다시 읽으면 같은 내용", normal.strip(), String.join("\n", TextFiles.readLines(target)).strip());
            check("저장 후 임시 파일(.tmp)이 남지 않음", false, new File(target.getPath() + ".tmp").exists());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    // ------------------------------------------------------------------ 도구

    /** 예외를 던질 수 있는 동작 (Runnable은 checked 예외를 못 던지므로 따로 만든 인터페이스) */
    private interface Action {
        void run() throws Exception;
    }

    private static void runGroup(String title, Runnable group) {
        System.out.println();
        System.out.println("[" + title + "]");
        try {
            group.run();
        } catch (RuntimeException e) {
            record(false, title + " - 예상하지 못한 예외: " + e);
        }
    }

    private static void check(String name, Object expected, Object actual) {
        boolean ok = expected == null ? actual == null : expected.equals(actual);
        record(ok, ok ? name : name + " (기대: " + expected + ", 실제: " + actual + ")");
    }

    private static void expectThrows(String name, Class<? extends Exception> expected, Action action) {
        try {
            action.run();
            record(false, name + " (예외가 나지 않음)");
        } catch (Exception e) {
            boolean ok = expected.isInstance(e);
            record(ok, ok ? name + "  → " + e.getClass().getSimpleName() + ": " + e.getMessage()
                    : name + " (다른 예외: " + e + ")");
        }
    }

    private static void record(boolean ok, String message) {
        if (ok) {
            passed++;
            System.out.println("  PASS  " + message);
        } else {
            failed++;
            failures.add(message);
            System.out.println("  FAIL  " + message);
        }
    }

    private static ParseResult load(File file) {
        try {
            return new ChatFileLoader().load(file);
        } catch (IOException | UnsupportedFormatException e) {
            throw new IllegalStateException(file + " 를 읽지 못함: " + e.getMessage(), e);
        }
    }

    private static ChatRoom sampleRoom() {
        return load(new File("sample/sample_chat.txt")).getRoom();
    }

    private static void writeBytes(File file, byte[] bytes) {
        try (OutputStream out = new FileOutputStream(file)) {
            out.write(bytes);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static File makeTempDir() {
        try {
            File dir = File.createTempFile("talklens-test", "");
            if (!dir.delete() || !dir.mkdir()) {
                throw new IOException("임시 폴더를 만들 수 없습니다: " + dir);
            }
            return dir;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void deleteRecursively(File file) {
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteRecursively(child);
            }
        }
        if (!file.delete()) {
            System.out.println("(임시 파일을 지우지 못함: " + file + ")");
        }
    }
}
