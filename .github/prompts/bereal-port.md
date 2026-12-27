`AGENTS.md` および `docs/development.md` の規約に従い、新しい BeReal リリース（環境変数 `TARGET_VERSION` / `VER_CODE`）への対応を実装してください。

## 利用可能な解析入力（リポジトリ外）

- `/tmp/bereal/base.apk`：署名検証済みの純正 BeReal Base APK
- `/tmp/bereal/dex/`：`base.apk` から展開済みの全 `classes*.dex`
- `/tmp/bereal/splits/`：同時に取得された `arm64-v8a` 等の Split APK（存在する場合、`lib/arm64-v8a/libpairipcore.so` 等を含む）
- `/tmp/bereal/jadx/`：`jadx` でデコンパイル済みのソースツリー

**絶対厳守**：
- `/tmp/bereal/` 配下の `.apk`、`.dex`、`.so`、デコンパイル出力、一時スクリプトや作業メモをリポジトリ内にコピーしたりコミットしたりしないでください。
- 外部サイト（APKMirror / APKPure / APKCombo 等）から過去バージョンの APK をダウンロードしようとしないでください（データセンター IP でブロックされる上、不要です）。

## コンテキスト圧縮（Compaction）対策と高速解析ルール（最重要）

`effort: max` では思考量が多く、全解析をメモリ（会話履歴）内だけに溜め込むと自動コンテキスト圧縮（`context compacted`）が発動した際に未保存の調査結果が失われて最初からやり直しになります。以下のルールを必ず守ってください。

1. **まず既存の動的リゾルバをアンカー辞書として読む**
   - ゼロから手探りでクラス構造を推測せず、まず以下を読んで各シンボルの確定条件（固有文字列・引数型・メソッド構造・32個の文字列プール仕様）を把握してください：
     - 直近の追加コミット：`git log -n 3 --grep="add support for BeReal version" -p`
     - 既存の検索アンカー定義：`app/src/main/kotlin/dev/tqmane/befuck/symbols/BeRealSymbolResolver.kt`、`FeedMediaSymbols.kt`、`FeedSyncSymbols.kt`、`PostMapSymbolResolver.kt`、`FriendGraphSymbols.kt`、`HostPairIpProgram.kt`、`checks/known-strings-3597523.json`
2. **大きな標準出力を出さない**
   - `dexdump` 全文や何百行ものソースをそのまま標準出力に流すとコンテキストを急激に消費します。`/tmp/bereal/` 上に Python 解析スクリプトを置き、マッチしたクラス名・メソッドシグネチャの要約（数十行以内）だけを標準出力に出してください。
3. **小単位ごとに即座にファイルへ書き出す（インクリメンタル保存）**
   - 作業開始時およびコンテキスト圧縮からの再開時は、まず `git status` と `/tmp/bereal/progress.json` の有無を確認し、既に保存済みの成果を再調査しないでください。
   - フェーズ完了を待たず、各サブグループ（各文字列プールやシンボル群）が特定でき次第すぐに `/tmp/bereal/progress.json` を更新し、リポジトリ側の対象ファイルも段階的に作成・更新してください：
     - **Phase 1**：README 4言語（`README.md`, `README.ja.md`, `README.zh-CN.md`, `README.ko.md`）を更新する。また環境変数 `STORE_UPDATED_EPOCH` が空文字でない整数文字列の場合のみ、`.github/bereal-google-play.json` の `"version"` を `TARGET_VERSION`、`"updated"` を `int(STORE_UPDATED_EPOCH)` に更新する（空文字の場合は `.github/bereal-google-play.json` を書き換えないこと）。
     - **Phase 2**：PairIP の 32 文字列プール、`PostMapMappings`、`FeedSync` シンボルを順に特定し、特定できた単位で都度 `/tmp/bereal/progress.json` に保存した上で、`PostMapMappings<ver>.kt`（必要な場合は `FeedSyncSymbols.kt`）を書き出す。
     - **Phase 3**：`HostClass` / `HostMethod` / 各種フック境界メソッドをグループごとに特定して `/tmp/bereal/progress.json` に都度追記し、`KnownMappings<ver>.kt` と `KnownMappings.kt` を書き出す。
     - **Phase 4**：前バージョンの `app/src/main/assets/befuck/symbols-*.json` をテンプレートとして Python スクリプトで `app/src/main/assets/befuck/symbols-${VER_CODE}.json` を生成・検証する。
     - **Phase 5**：`SymbolPresetTest.kt`、`HostPairIpProgramTest.kt` を更新し、`checks/MetadataCheck.java` に新バージョン用の検証メソッド（`check<VER>Mapping()`）を追加して必ず `MetadataCheck.main()` から呼び出すよう更新する。

## 最終検証

以下の検証コマンドをすべて実行し、エラーやテスト失敗がゼロになるまで修正してください：

1. `python3 checks/export_tabler.py && git diff --exit-code -- app/src/main/kotlin/dev/tqmane/befuck/ui/TablerIcon.kt app/src/main/res/drawable`
2. `python3 checks/check_known_strings.py`
3. `python3 checks/check_room_schema.py`
4. `python3 -m unittest discover -s checks -p 'test_*.py' -v`
5. `bash ./gradlew --no-daemon --continue :app:assembleDebug :app:checkModule :app:testDebugUnitTest :app:lintDebug`

最後に `git status` を確認し、追跡不要な一時ファイルがリポジトリ内に残っていない状態にしてから完了報告を日本語で簡潔に出力してください。
