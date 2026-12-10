# TalkLens: 카카오톡 대화 분석기

카카오톡 "대화 내보내기" TXT 파일을 **내 컴퓨터 안에서만** 읽어서, 누가 얼마나 말했는지·어떤 단어를 많이 썼는지·언제 대화가 많은지를 그래프로 보여주고, 메시지 검색과 북마크 관리를 할 수 있는 Java Swing 프로그램입니다.

![개요 화면](docs/screenshots/01_overview.png)

## 문제와 목표
- **문제:** 단톡방에 몇 달치 대화가 쌓이면 "그 맛집 이름 뭐였지?", "누가 제일 말이 많지?" 같은 질문에 답하려고 끝없이 스크롤해야 합니다. 분석해 주는 서비스가 있지만, 사적인 대화 파일을 외부 서버에 올려야 합니다.
- **목표:** 대화 파일을 어디에도 보내지 않고, 로컬 Java 프로그램만으로 분석·검색·북마크를 할 수 있게 합니다. 다른 사람에게 보여줄 보고서는 이름을 가려서 저장할 수 있습니다.

## 주요 기능
| # | 기능 | 내용 | 종류 |
|---|---|---|---|
| 1 | 대화 불러오기 | 형식 자동 판별, 여러 줄 메시지 합치기, 입장·퇴장·삭제 안내 분리, 읽지 못한 줄 번호 보고. 별도 스레드에서 읽어서 화면이 멈추지 않음 | 파일 입력 |
| 2 | 개요 | 메시지 수·참여자·기간·대화한 날 요약, 참여자별 비율 원그래프와 통계 표 (글자 수, 사진, 이모티콘, 링크) | 분석 |
| 3 | 단어 순위 | 조사·ㅋㅋ를 정리해서 많이 쓴 단어 TOP N (5~30, 슬라이더), 사람별 보기. **막대를 클릭하면 그 단어로 검색** | 분석 |
| 4 | 시간 패턴 | 시간대별(0~23시)·요일별 막대그래프, 가장 활발한 시간·요일, 가장 바빴던 날 TOP 5 | 분석 |
| 5 | 대화 흐름 | N분 이상 공백이면 새 대화로 나눠서 누가 대화를 먼저 시작하는지, 사람별 평균 답장 시간 (N은 슬라이더로 10~180분) | 분석 |
| 6 | 단톡방 어워드 | 수다왕, 새벽 요정, ㅋㅋ 장인, 사진 작가, 정보통, 대화 개시자, 답장 번개 (7개 상) | 분석 |
| 7 | 검색 | 키워드·보낸 사람·날짜 범위로 찾기, 고른 메시지의 앞뒤 대화 보기 | 분석 |
| 8 | 북마크 | **추가**(검색 결과 더블클릭) · **조회**(태그별) · **수정**(태그·메모) · **삭제**(확인 후). `data/bookmarks.csv`에 저장 | CRUD + 파일 저장 |
| 9 | 설정 | 불용어(순위에서 뺄 단어)와 별명 병합 규칙("민수(폰)" → "민수") 추가·삭제. `data/stopwords.txt`, `data/aliases.csv`에 저장 | CRUD + 파일 저장 |
| 10 | 보고서 저장 | 분석 결과를 텍스트 보고서로 저장. 이름을 "참여자 A, B…"로 가리는 익명 모드 | 파일 출력 |

북마크와 설정은 바꿀 때마다 바로 파일에 저장되고, 프로그램을 다시 켜면 그대로 불러옵니다. 저장하다 실패하면 변경을 되돌리고 오류를 알려줍니다.

## 실행 환경
- JDK 17 이상 (개발·테스트: Eclipse Temurin 25, `--release 17`로 컴파일 확인)
- 외부 라이브러리 없음 (표준 Java SE만 사용)
- Windows 11에서 개발·확인. Swing이므로 macOS·Linux에서도 실행됩니다.

## 실행 방법
프로젝트 폴더(`TalkLens`)에서 실행합니다. `data/`, `sample/` 폴더를 현재 폴더 기준으로 찾기 때문입니다.

**가장 간단한 방법 (컴파일 + 실행)**
```powershell
.\run.bat
```
```bash
sh run.sh
```
뒤에 파일 경로를 붙이면 그 대화를 바로 엽니다. 예: `.\run.bat sample\demo_chat.txt`

**직접 명령으로 실행 (Windows PowerShell)**
```powershell
javac -encoding UTF-8 -d out (Get-ChildItem -Recurse -Filter *.java src).FullName
java -cp out talklens.Main
```

**직접 명령으로 실행 (macOS / Linux)**
```bash
find src -name "*.java" > sources.txt
javac -encoding UTF-8 -d out @sources.txt
java -cp out talklens.Main
```

**IDE (IntelliJ / Eclipse):** `src` 폴더를 소스 폴더로 지정하고 `talklens.Main`을 실행합니다. 실행 설정의 작업 폴더(Working directory)는 `TalkLens` 폴더로 맞춥니다.

## 사용 방법
1. 프로그램을 켜고 툴바의 **예제 대화**를 누르면 `sample/demo_chat.txt`(가상의 5명, 2주, 719개 메시지)가 열립니다.
2. 탭을 옮겨 가며 분석 결과를 봅니다. `Ctrl+1` ~ `Ctrl+8`로 탭을 바로 바꿀 수 있습니다.
3. **단어** 탭에서 막대를 클릭하면 **검색** 탭으로 넘어가 그 단어가 나온 메시지가 나옵니다.
4. 검색 결과를 더블클릭(또는 Enter)하면 태그와 메모를 입력해 북마크할 수 있습니다.
5. **북마크** 탭에서 태그별로 보고, 더블클릭으로 수정, `Delete` 키로 삭제합니다.
6. **설정** 탭에서 불용어나 별명 규칙을 추가하면 모든 탭이 바로 다시 계산됩니다.
   예제 대화에는 "도윤"과 "도윤(폰)"이 섞여 있으니 `도윤(폰) → 도윤` 규칙을 추가해 보세요.
7. `Ctrl+S`로 보고서를 저장합니다. 익명으로 저장할지 먼저 물어봅니다.

### 내 대화 분석하기
1. PC 카카오톡에서 대화방을 열고 오른쪽 위 메뉴(≡) → **대화 내용 → 대화 내보내기**로 TXT 파일을 저장합니다.
2. 저장한 파일을 `my_chats/` 폴더에 넣습니다. (이 폴더는 `.gitignore`에 들어 있어 GitHub에 올라가지 않습니다.)
3. **대화 열기**(`Ctrl+O`)로 그 파일을 엽니다.
4. 같은 사람이 PC·휴대폰에서 다른 이름으로 보이면 **설정** 탭에서 별명 규칙으로 합치고, 남에게 보여줄 결과는 `Ctrl+S` → **익명 저장**을 고릅니다.

북마크와 별명 규칙에는 실제 이름과 메시지가 들어가므로 `data/bookmarks.csv`, `data/aliases.csv`, `reports/`도 `.gitignore`로 제외되어 있습니다.

> ⚠️ 실제 대화 파일은 GitHub에 올리지 마세요. 이 저장소의 `sample/` 파일은 모두 직접 만든 가상 대화입니다.

## 화면
| 단어 순위 | 시간 패턴 |
|---|---|
| ![단어](docs/screenshots/02_words.png) | ![시간](docs/screenshots/03_time.png) |
| **대화 흐름** | **어워드** |
| ![대화 흐름](docs/screenshots/04_flow.png) | ![어워드](docs/screenshots/05_awards.png) |
| **검색** | **북마크** |
| ![검색](docs/screenshots/06_search.png) | ![북마크](docs/screenshots/07_bookmarks.png) |

## 프로그램 구조
```
src/talklens/
├── Main.java              시작점 (이벤트 분배 스레드에서 화면 생성)
├── model/                 Message, MessageType(enum), ChatRoom, Bookmark
├── parser/                ChatParser(인터페이스) ← AbstractChatParser(추상) ← PcChatParser / AndroidChatParser / IosChatParser
│                          ParserFactory(형식 판별), ChatFileLoader(파일 읽기), ParseResult, KoreanTime(오전/오후 → 24시)
├── analyzer/              Analyzer<R>(제네릭 인터페이스) ← Participant / WordFrequency / TimeActivity / ConversationFlow 분석기
│   │                      FrequencyCounter<T>(제네릭 빈도 계산), Tokenizer(단어 자르기)
│   └── award/             Award(추상) ← 상 7개 (Talkative, NightOwl, Laugh, Photo, Link, Starter, QuickReply), AwardAnalyzer
├── search/                SearchQuery(조건 검증), SearchEngine(검색, 앞뒤 대화)
├── storage/               BookmarkRepository(CSV), SettingsRepository(불용어·별명), ReportExporter(보고서)
├── service/               Workspace(프로그램 상태), BookmarkManager·SettingsManager(CRUD + 검증 + 저장), DataChangeListener
├── ui/                    MainFrame(메뉴·툴바·탭), RoomView(인터페이스), BookmarkDialog(모달), StatusAnimator(스레드)
│   ├── chart/             BarChartPanel, PieChartPanel (paintComponent로 직접 그림), BarClickListener
│   └── panel/             탭 8개: Overview, Word, Time, Flow, Award, Search, Bookmark, Settings
├── util/                  TextFiles(UTF-8 파일 읽기·쓰기), CsvUtil, Text(한글 폭 맞춤)
├── exception/             ChatParseException, UnsupportedFormatException, InvalidInputException, DataNotFoundException
└── test/SelfTest.java     자동 테스트 89개
```
**계층:** 화면(ui) → 서비스(service) → 분석·검색·저장(analyzer, search, storage) → 모델(model). 화면 코드 없이도 분석 기능을 쓸 수 있어서 SelfTest가 화면 없이 모든 기능을 검사합니다.

- **새 대화 형식 추가:** `ChatParser`를 구현해 `ParserFactory`에 등록 (안드로이드·아이폰 파서는 자리만 만들어 둠)
- **새 상 추가:** `Award`를 상속해 `score()`만 구현하고 `AwardAnalyzer`에 추가하면 어워드 화면은 고칠 필요 없음
- **새 탭 추가:** `RoomView`를 구현해 `MainFrame.addTab()`으로 등록

## 강의 내용 활용
| 강의 | 사용한 곳 |
|---|---|
| 5장 상속·추상 클래스·인터페이스 | `Award`(추상) ← 상 7개, `AbstractChatParser`(템플릿 메소드) ← 형식별 파서, `ChatParser`·`Analyzer<R>`·`RoomView`·`DataChangeListener` 인터페이스, `ArrayList<Award>`에 업캐스팅해 `evaluate()` 한 번으로 각자 다른 `score()` 실행(동적 바인딩), `toString()`·`equals()`·`hashCode()` 오버라이딩 |
| 6장 패키지·String·StringBuffer·StringTokenizer | 기능별 패키지 13개, `Tokenizer`의 `StringTokenizer`, 보고서·요약 문장을 `StringBuffer`로 조립, 래퍼 클래스(`Integer`, `Double`) |
| 7장 제네릭·컬렉션 | `FrequencyCounter<T>`(직접 만든 제네릭 클래스, 내부 `HashMap<T,Integer>`), `ArrayList`, `HashMap`, `HashSet`, `LinkedHashSet`, `Vector`(JList 데이터), `Iterator.remove()`로 북마크 삭제, `Collections.sort()` + 익명 `Comparator`, `Comparable` 구현 |
| 8장 입출력 스트림·File | `FileInputStream` → `InputStreamReader("UTF-8")` → `BufferedReader`로 읽기, `BufferedWriter`·`OutputStreamWriter`로 쓰기, `File`로 존재·폴더·크기 확인과 `mkdirs()` |
| 예외 처리 | 직접 만든 checked 예외 4개, `FileNotFoundException`·`IOException` 구분 처리, 저장 실패 시 되돌리기(rollback), 손상된 저장 줄은 건너뛰고 경고 |
| 9장 스윙 기초·배치관리자 | `JFrame`, `BorderLayout`(창·탭 기본 구조), `FlowLayout`(입력 줄), `GridLayout`(요약 카드, 참여자 표, 어워드 카드) |
| 10장 이벤트 | 익명 클래스 리스너(`ActionListener`, `ItemListener`, `ChangeListener`, `ListSelectionListener`), `MouseAdapter`(막대 클릭, 더블클릭), `MouseMotionAdapter`(막대 위 툴팁), `KeyAdapter`(Enter, Delete), 직접 만든 리스너 `BarClickListener`·`DataChangeListener` |
| 11장 스윙 컴포넌트 | `JLabel`, `JButton`, `JTextField`, `JTextArea`, `JList`(`setListData(Vector)`), `JComboBox`(편집 가능), `JRadioButton`+`ButtonGroup`, `JSlider`, `JScrollPane`, `JTabbedPane`, 툴팁 |
| 12장 그래픽 | `paintComponent()` 오버라이딩, `fillRect`·`fillRoundRect`·`fillArc`·`fillOval`·`drawLine`·`drawString`, `Color`, `Font`, `FontMetrics`(글자 폭으로 배치), `repaint()` |
| 13장 스레드 | `Runnable`을 구현한 내부 클래스 `LoadTask`로 파일 읽기, `Thread`를 상속한 `StatusAnimator`(flag + `interrupt()`로 종료), `synchronized` 메소드(`Workspace`), `SwingUtilities.invokeLater()` |
| 14장 메뉴·툴바·다이얼로그 | `JMenuBar`·`JMenu`·`JMenuItem`(단축키), `JToolBar`, 모달 `JDialog`(`BookmarkDialog`), `JOptionPane`(확인·경고·오류), `JFileChooser`(열기·저장, 확장자 필터) |

## 테스트 기록

### 자동 테스트 (SelfTest)
```powershell
.\run.bat test
```
또는 `java "-Dstdout.encoding=UTF-8" -cp out talklens.test.SelfTest` (컴파일 후). 임시 폴더를 만들어 쓰므로 `data/`의 실제 데이터는 건드리지 않습니다.

마지막 실행 결과 (2026-12-07): **통과 89개, 실패 0개**

| 그룹 | 개수 | 주요 확인 내용 |
|---|---|---|
| 1. 파일 읽기와 해석 | 15 | 메시지 23개·참여자 4명, 오전 12:05 → 00:05, 오후 12:30 → 12:30, 3줄 메시지 합치기, "사진 3장", 날짜 줄보다 먼저 나온 메시지 보고, BOM 파일 |
| 2. 파일 읽기 예외 | 5 | 없는 파일, 카톡이 아닌 파일, 빈 파일, 폴더, UTF-8이 아닌(MS949) 파일 |
| 3. 단어 분석 | 8 | ㅋㅋ 떼기, 조사 떼기, 링크·숫자 제외, 빈도 정렬(동점 처리), 불용어 제외, 사람별 |
| 4. 시간·흐름·참여자 | 11 | 합계 일치, 빈 대화방, 대화 나누기, 시작한 사람, 평균 답장 시간 계산값, 잘못된 기준값 |
| 5. 어워드 | 6 | 상별 수상자, 조건 미달이면 수상자 없음 |
| 6. 검색 | 10 | 빈 조건, 없는 날짜(2/30), 잘못된 형식, 시작 > 끝, 대소문자, 날짜 범위, 앞뒤 대화 |
| 7. CSV | 2 | 쉼표·따옴표·줄바꿈·역슬래시가 든 값 저장 후 복원 |
| 8. 북마크 CRUD | 16 | 추가·조회·수정·삭제, 중복, 21자 태그, 없는 번호, 재시작 후 유지, 손상된 줄 건너뛰기 |
| 9. 설정 | 11 | 불용어 중복·띄어쓰기, 별명 자기 자신·연쇄 규칙 거부, 재시작 후 유지, 병합 결과 |
| 10. 보고서 | 5 | 익명 보고서에 실제 이름 없음, 파일 저장 후 내용 일치 |

### 화면·실제 데이터 확인
| 구분 | 상황 | 기대 결과 | 결과 |
|---|---|---|---|
| 정상 | 실제 PC 내보내기 파일 (59개 메시지, 저장소에 올리지 않음) | 줄 수로 센 메시지 수와 일치 | ✅ |
| 정상 | `sample/demo_chat.txt` 불러오기 (별도 스레드) | 719개, 5명, 실패 0줄, 창 제목 변경 | ✅ |
| 정상 | 8개 탭 화면 그리기 (`docs/screenshots/`) | 그래프·표·목록이 데이터대로 표시 | ✅ |
| 정상 | 별명 규칙 `도윤(폰) → 도윤` | 참여자 6명 → 5명으로 합쳐짐 | ✅ |
| 정상 | 단어 막대 클릭과 같은 동작(`searchKeyword("과제")`) | 검색 탭으로 이동, 결과와 앞뒤 대화 표시 | ✅ |

## 개선 기록
| 날짜 | 발견한 문제 | 원인 | 수정 |
|---|---|---|---|
| 2026-12-06 | (콘솔 버전) PowerShell로 입력을 넘기면 첫 메뉴 숫자를 인식하지 못함 | 입력 맨 앞에 보이지 않는 BOM이 붙음 | 입력에서 BOM 제거. 이후 파일 읽기(`ChatFileLoader`)에도 같은 처리를 넣음 |
| 2026-12-07 | 실제 파일에서 삭제된 메시지 알림이 앞 사람 메시지 내용에 붙음 | PC 형식은 삭제 메시지를 이름·시각 없이 `메시지가 삭제되었습니다.` 한 줄로 남김 → 여러 줄 메시지로 오인 | 삭제 알림 패턴을 따로 인식해 개수만 집계 |
| 2026-12-07 | 날짜 줄보다 먼저 나온 메시지가 경고 없이 사라짐 | 첫 날짜 줄 앞을 모두 머리말로 처리 | 첫 메시지 줄에서도 머리말을 끝내고, 날짜 없는 메시지는 "읽지 못한 줄"로 보고 |
| 2026-12-07 | 콘솔 버전은 기능이 2개뿐이고, 만든 데이터를 저장하지 않음 (과제 조건 1·4 미달) | 분석 위주 설계 | Swing 화면으로 바꾸고 북마크·불용어·별명 CRUD와 파일 저장 추가, `java.nio` 대신 강의에서 배운 `java.io` 스트림으로 교체 |
| 2026-12-07 | 단어·북마크 탭의 콤보박스가 처음에 빈칸으로 보임 | 이전 선택값이 없을 때 `setSelectedItem(null)`을 호출해 선택이 지워짐 | 이전 값이 있을 때만 다시 선택 |
| 2026-12-07 | 평균 답장 시간 그래프에서 가장 느린 사람이 강조됨 | 막대그래프가 항상 가장 큰 값을 강조 | `setHighlightLowest(true)` 옵션을 추가해 가장 빠른 사람을 강조 |
| 2026-12-07 | 날짜 오류 문구가 "시작 날짜 날짜를…"로 겹침 | 필드 이름에 이미 "날짜"가 들어 있음 | 문구를 "시작 날짜는 2026-12-07처럼…"으로 수정 |
| 2026-12-08 | 직접 실행해 보니 개요 탭 표의 숫자 끝자리가 잘림 ("0"이 "C"로 보임) | Windows 화면 배율에서 오른쪽 정렬 글자가 칸 너비를 1~2픽셀 넘음 | 표 칸에 오른쪽 여백 8픽셀 추가 |

## 문서

| 문서 | 위치 |
|------|------|
| 프로젝트 개요 발표자료 (PDF, 34쪽): 문제 정의, 사용 시나리오, 데이터 흐름도, UML 클래스 다이어그램, 설계 결정, 핵심 코드, 번호 표시한 실행 화면, 분석 결과 그래프, 테스트 · 요구사항 추적표 | [docs/TalkLens_Presentation.pdf](docs/TalkLens_Presentation.pdf) |
| 실행 화면 캡처 (`ann_*.png`는 번호 표시한 화면) | [docs/screenshots/](docs/screenshots/) |
| 자동 테스트 실행 결과 (테스트 번호 T1-01 ~ T10-05) | [docs/src/test_output.txt](docs/src/test_output.txt) |
| 문서 원본 (HTML)과 생성 스크립트 | [docs/src/](docs/src/) |

발표자료는 `docs/src/presentation.html`을 Chrome으로 인쇄해 만든다. 그림은 모두 스크립트로 만든다.

- `visuals.py`: UML · 데이터 흐름도 · 분석 결과 그래프 · 테스트 표 (분석 값은 `tools/AnalysisDump.java`가 예제 대화를 실제 분석기로 계산한 `analysis.json`)
- `annotate.py`: 캡처 화면에 번호 표시 (좌표는 캡처할 때 기록한 Swing 컴포넌트 위치)
- `build_docs.py`: 패키지별 코드 줄 수를 직접 세고, 위 결과를 넣어 PDF로 인쇄

```
python docs/src/build_docs.py --name "이름" --sid "학번" --dept "학과" --github "https://github.com/아이디/TalkLens"
```

## 알려진 한계
- PC 형식의 삭제된 메시지는 누가 삭제했는지 파일에 남지 않아 사람별 통계에 넣을 수 없습니다.
- 한국어 형태소 분석기 없이 단어를 자르므로 "하자", "했어" 같은 활용형이 그대로 순위에 나올 수 있습니다. 설정 탭에서 불용어로 뺄 수 있습니다.
- 지금은 PC 카카오톡 내보내기 형식만 읽습니다. 안드로이드·아이폰 형식은 파서 자리만 만들어 두었습니다.
- 카카오톡 버전이나 언어 설정에 따라 내보내기 형식이 다를 수 있습니다.

## 문제 해결
- **콘솔에서 테스트 결과 한글이 깨질 때:** `java "-Dstdout.encoding=UTF-8" -cp out talklens.test.SelfTest` 처럼 출력 인코딩을 지정합니다. (PowerShell에서는 따옴표가 꼭 필요합니다.) `run.bat test`는 이 설정을 자동으로 넣습니다.
- **"파일을 찾을 수 없습니다"(예제 대화):** 프로젝트 폴더(`TalkLens`)에서 실행했는지 확인합니다.
