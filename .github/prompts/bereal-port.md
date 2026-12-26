`AGENTS.md` および `docs/development.md` の規約に従い、新しい BeReal リリース（環境変数 `TARGET_VERSION` / `VER_CODE`）への対応を実装してください。

## 利用可能な解析入力（リポジトリ外）

- `/tmp/bereal/base.apk`：署名検証済みの純正 BeReal Base APK
- `/tmp/bereal/splits/`：同時に取得された `arm64-v8a` 等の Split APK（存在する場合）
- `/tmp/bereal/jadx/`：`jadx` でデコンパイル済みのソースツリー

**絶対厳守**：`/tmp/bereal/` 配下の `.apk`、`.dex`、`.so`、デコンパイル出力、一時スクリプトやダンプファイルをリポジトリ内にコピーしたりコミットしたりしないでください。

## 実装ステップ

1. 直近のバージョン追加コミット（`git log -n 5 --grep="add support for BeReal version" -p` や `git show 54fca678`）を確認し、必要な変更パターンを把握してください。
2. `/tmp/bereal/base.apk` および `/tmp/bereal/jadx/` を解析し、前バージョンのマッピングとの対応関係を特定して以下を追加・更新してください：
   - `app/src/main/assets/befuck/symbols-${VER_CODE}.json`
   - `app/src/main/kotlin/dev/tqmane/befuck/symbols/` 配下のバージョン別マッピング（`KnownMappings<ver>.kt`、必要に応じて `PostMapMappings<ver>.kt`、`FeedSyncSymbols.kt` 等）および `KnownMappings.kt` への登録
   - `app/src/test/kotlin/dev/tqmane/befuck/symbols/SymbolPresetTest.kt`、`HostPairIpProgramTest.kt` 等の単体テスト
   - `checks/MetadataCheck.java` の新バージョン検証メソッド追加と呼び出し
   - `.github/bereal-google-play.json`（環境変数 `STORE_UPDATED_EPOCH` が設定されている場合はその `updated` 値と `TARGET_VERSION` に更新）
   - 4 言語すべての README（`README.md`, `README.ja.md`, `README.zh-CN.md`, `README.ko.md`）の対応バージョン表記
3. 以下の検証コマンドをすべて実行し、エラーやテスト失敗がゼロになるまで修正してください：
   - `python3 checks/export_tabler.py && git diff --exit-code -- app/src/main/kotlin/dev/tqmane/befuck/ui/TablerIcon.kt app/src/main/res/drawable`
   - `python3 checks/check_known_strings.py`
   - `python3 checks/check_room_schema.py`
   - `python3 -m unittest discover -s checks -p 'test_*.py' -v`
   - `bash ./gradlew --no-daemon --continue :app:assembleDebug :app:checkModule :app:testDebugUnitTest :app:lintDebug`
4. `git status` を確認し、追跡不要な一時ファイルが残っていない状態にしてから完了報告を日本語で簡潔に出力してください。
