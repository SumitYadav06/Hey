#!/bin/bash
set -e
export JAVA_HOME=${JAVA_HOME:-$HOME/workspace/tools/jdk17}
export PATH=$JAVA_HOME/bin:$PATH
SDK=${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/workspace/tools/android-sdk}}
BT=${BUILD_TOOLS:-$SDK/build-tools/android-14}
AJAR=${ANDROID_JAR:-$SDK/platforms/android-34/android.jar}
cd "$(dirname "$0")"
rm -rf build && mkdir -p build/classes build/gen build/libs app/libs
# Binary repo me na ho to Maven se le lo (GitHub build ke liye)
[ -f app/libs/vosk-android-0.3.47.aar ] || curl -fsSL -o app/libs/vosk-android-0.3.47.aar https://repo1.maven.org/maven2/com/alphacephei/vosk-android/0.3.47/vosk-android-0.3.47.aar
[ -f app/libs/jna-5.13.0.aar ] || curl -fsSL -o app/libs/jna-5.13.0.aar https://repo1.maven.org/maven2/net/java/dev/jna/jna/5.13.0/jna-5.13.0.aar
# Video/icon binary repo me na ho to placeholder banao taaki build na ruke
python3 - <<'PYEOF'
import os,struct,zlib
def png(path):
    if os.path.exists(path): return
    os.makedirs(os.path.dirname(path),exist_ok=True)
    w=h=192; raw=b''.join(b'\x00'+bytes([40,10,80,255])*w for _ in range(h))
    def chunk(t,d): return struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d)&0xffffffff)
    open(path,'wb').write(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',w,h,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw))+chunk(b'IEND',b''))
for d in ['drawable','drawable-xxxhdpi','mipmap-hdpi','mipmap-mdpi','mipmap-xhdpi','mipmap-xxhdpi','mipmap-xxxhdpi']:
    png(f'app/src/main/res/{d}/ic_launcher.png'); png(f'app/src/main/res/{d}/ic_launcher_round.png')
png('app/src/main/res/drawable-xxxhdpi/ic_launcher_foreground.png')
os.makedirs('app/src/main/res/drawable-nodpi',exist_ok=True)
if not os.path.exists('app/src/main/res/drawable-nodpi/heyshri_poster.jpg'):
    open('app/src/main/res/drawable-nodpi/heyshri_poster.jpg','wb').write(bytes.fromhex('ffd8ffe000104a46494600010100000100010000ffdb004300')+bytes([16]*64)+bytes.fromhex('ffc00011080001000103011100021101031101ffc4001f0000010501010101010100000000000000000102030405060708090a0bffda0008010100003f00fbffd9'))
os.makedirs('app/src/main/res/raw',exist_ok=True)
if not os.path.exists('app/src/main/res/raw/heyshri_live_bg.mp4'):
    open('app/src/main/res/raw/heyshri_live_bg.mp4','wb').write(b'\x00\x00\x00\x18ftypmp42\x00\x00\x00\x00mp42isom')
PYEOF
# Vosk (Apache-2.0, alphacep/vosk-android) + JNA: classes + phone wale .so
for aar in app/libs/vosk-android-0.3.47.aar app/libs/jna-5.13.0.aar; do
  d=build/libs/$(basename "$aar" .aar); mkdir -p "$d"
  unzip -o -q "$aar" -d "$d"
done
VOSK_JAR=build/libs/vosk-android-0.3.47/classes.jar
JNA_JAR=build/libs/jna-5.13.0/classes.jar
$BT/aapt2 compile --dir app/src/main/res -o build/res.zip
# Hindi voice model app ke andar (v7.15): download intezaar nahi.
# Repo me na ho to yahin se le lo (GitHub build).
mkdir -p app/src/main/assets
[ -f app/src/main/assets/vosk-model-small-hi-0.22.zip ] || curl -fsSL -o app/src/main/assets/vosk-model-small-hi-0.22.zip https://alphacephei.com/vosk/models/vosk-model-small-hi-0.22.zip
$BT/aapt2 link -o build/unsigned.apk -I $AJAR --manifest app/src/main/AndroidManifest.xml \
  -A app/src/main/assets \
  --min-sdk-version 26 --target-sdk-version 34 --version-code 102 --version-name 7.47 \
  --java build/gen build/res.zip
$JAVA_HOME/bin/javac -encoding UTF-8 -source 17 -target 17 -cp $AJAR:$VOSK_JAR:$JNA_JAR -d build/classes \
  $(find app/src/main/java build/gen -name '*.java')
$BT/d8 --lib $AJAR --min-api 26 --output build/dex.zip \
  $(find build/classes -name '*.class') $VOSK_JAR $JNA_JAR
cd build && unzip -o -q dex.zip classes.dex && zip -q unsigned.apk classes.dex && cd ..
# TinyASR (v7.45, Apache-2.0 dkaraush/tinyasr): Rust lib + JNI bridge.
# Guard: ye step fail ho to bhi APK bane (app Google/Vosk se
# chalegi) — PAR chup-chaap skip band (v7.46). v7.45 me .so bana
# hi nahi tha aur wajah /dev/null me chhupi thi: sparse-checkout
# ko 'Cargo.toml' (file) diya tha, git ne fatal diya, src/ aaya hi
# nahi, cargo fail hota raha. Ab har fail ki wajah log me saaf
# print hogi aur aakhir me APK ke andar .so hai ya nahi verify
# hoga.
TINY_OK=0
TINY_WHY="step chala hi nahi"
(
set +e
echo "=== TinyASR native build shuru (fail ho to APK phir bhi banega, wajah neeche dikhegi) ==="
fail() { echo "::warning::TinyASR NAHI BANA: $1"; echo "$1" > build/tinyasr-why.txt; exit 0; }
NDK="${ANDROID_NDK_HOME:-${ANDROID_NDK_ROOT:-}}"
[ -z "$NDK" ] && NDK=$(ls -d "$SDK"/ndk/* 2>/dev/null | sort -V | tail -1)
[ -z "$NDK" ] && NDK=$(ls -d "$HOME"/Android/Sdk/ndk/* /usr/local/lib/android/sdk/ndk/* 2>/dev/null | sort -V | tail -1)
echo "TinyASR: SDK=$SDK NDK=${NDK:-<nahi mila>}"
if [ -z "$NDK" ] || [ ! -d "$NDK/toolchains/llvm" ]; then
  fail "NDK nahi mila (ANDROID_NDK_HOME=${ANDROID_NDK_HOME:-khali}, SDK=$SDK)"
fi
export PATH="$HOME/.cargo/bin:$PATH"
if ! command -v cargo >/dev/null 2>&1; then
  echo "TinyASR: cargo nahi hai, rustup se la rahe hain…"
  curl -fsSL https://sh.rustup.rs | sh -s -- -y --profile minimal --default-toolchain stable \
    || fail "rustup install fail"
  export PATH="$HOME/.cargo/bin:$PATH"
fi
command -v cargo >/dev/null 2>&1 || fail "cargo ab bhi nahi mila"
echo "TinyASR: $(cargo --version 2>&1), $(rustc --version 2>&1)"
TC="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"
[ -d "$TC" ] || TC=$(ls -d "$NDK"/toolchains/llvm/prebuilt/*/bin 2>/dev/null | head -1)
[ -n "$TC" ] && [ -d "$TC" ] || fail "NDK toolchain bin nahi mila: $NDK/toolchains/llvm/prebuilt"
echo "TinyASR: toolchain=$TC"
SRC=build/tinyasr-src
rm -rf "$SRC"
# Sparse clone: sirf DIRECTORY naam do (src, include). Root ki
# files (Cargo.toml) sparse me khud aa jati hain. File ka naam
# dene par git fatal deta hai — v7.45 ki asal galti yahi thi.
if git clone --depth 1 --filter=blob:none --sparse \
      https://github.com/dkaraush/tinyasr "$SRC" 2>build/tinyasr-clone.log \
   && (cd "$SRC" && git sparse-checkout set src include) >>build/tinyasr-clone.log 2>&1 \
   && [ -f "$SRC/Cargo.toml" ] && [ -f "$SRC/src/lib.rs" ]; then
  echo "TinyASR: source aa gaya (sparse)"
else
  echo "TinyASR: sparse clone fail, wajah:"; tail -5 build/tinyasr-clone.log
  echo "TinyASR: poora clone try kar rahe hain…"
  rm -rf "$SRC"
  git clone --depth 1 https://github.com/dkaraush/tinyasr "$SRC" \
    || fail "tinyasr clone fail (sparse aur poora dono)"
  [ -f "$SRC/Cargo.toml" ] && [ -f "$SRC/src/lib.rs" ] \
    || fail "clone ke baad bhi Cargo.toml/src/lib.rs nahi mila"
fi
mkdir -p "$SRC/.cargo"
cat > "$SRC/.cargo/config.toml" <<EOF
[target.aarch64-linux-android]
linker = "$TC/aarch64-linux-android26-clang"
[target.armv7-linux-androideabi]
linker = "$TC/armv7a-linux-androideabi26-clang"
EOF
BUILT=""
for pair in "aarch64-linux-android arm64-v8a aarch64-linux-android26-clang" \
            "armv7-linux-androideabi armeabi-v7a armv7a-linux-androideabi26-clang"; do
  set -- $pair; TARGET=$1; ABI=$2; CLANG=$3
  echo "--- TinyASR $ABI ($TARGET) ---"
  [ -x "$TC/$CLANG" ] || { echo "::warning::TinyASR $ABI: clang nahi mila $TC/$CLANG"; continue; }
  if ! rustup target add "$TARGET" >build/tinyasr-target-$ABI.log 2>&1; then
    echo "::warning::TinyASR $ABI: rustup target add fail, wajah:"
    tail -5 build/tinyasr-target-$ABI.log; continue
  fi
  # CC/AR bhi do: koi build-script C code compile kare to NDK
  # wala compiler hi use ho, host wala nahi.
  TRIPLE_ENV=$(echo "$TARGET" | tr 'a-z-' 'A-Z_')
  if (cd "$SRC" && \
      env "CC_${TARGET//-/_}=$TC/$CLANG" "AR_${TARGET//-/_}=$TC/llvm-ar" \
          "CARGO_TARGET_${TRIPLE_ENV}_LINKER=$TC/$CLANG" \
          timeout 900 cargo build --release --features c-api \
            --target "$TARGET") >build/tinyasr-cargo-$ABI.log 2>&1; then
    echo "TinyASR $ABI: cargo build OK"
  else
    echo "::warning::TinyASR $ABI: cargo build FAIL, aakhri lines:"
    tail -25 build/tinyasr-cargo-$ABI.log; continue
  fi
  LIB="$SRC/target/$TARGET/release/libtinyasr.a"
  if [ ! -f "$LIB" ]; then
    echo "::warning::TinyASR $ABI: libtinyasr.a nahi bani ($LIB)"
    ls -la "$SRC/target/$TARGET/release/" 2>/dev/null | head -20
    continue
  fi
  mkdir -p "build/tinyasr-lib/$ABI"
  if "$TC/$CLANG" -shared -fPIC -O2 -Iapp/src/main/cpp \
      app/src/main/cpp/tinyasr_jni.c "$LIB" -lm -ldl -llog \
      -o "build/tinyasr-lib/$ABI/libheyshrijni.so" \
      2>build/tinyasr-jni-$ABI.log; then
    echo "TinyASR $ABI ban gaya: $(ls -lh build/tinyasr-lib/$ABI/libheyshrijni.so | awk '{print $5}')"
    BUILT="$BUILT $ABI"
  else
    echo "::warning::TinyASR $ABI: JNI link FAIL, wajah:"
    cat build/tinyasr-jni-$ABI.log
  fi
done
if [ -n "$BUILT" ]; then
  echo "=== TinyASR BAN GAYA:$BUILT ==="
  echo "ban gaya:$BUILT" > build/tinyasr-why.txt
else
  fail "koi ABI nahi bani — upar cargo/JNI ki wajah dekho"
fi
exit 0
) || echo "::warning::TinyASR step crash — APK Google/Vosk sunne ke saath banega"
[ -f build/tinyasr-why.txt ] && TINY_WHY=$(cat build/tinyasr-why.txt)
case "$TINY_WHY" in ban\ gaya*) TINY_OK=1;; esac
# Native libs: sirf arm64 + armv7 (phone), x86 chhodo size ke liye
mkdir -p build/apk-lib/lib/arm64-v8a build/apk-lib/lib/armeabi-v7a
if [ -f build/tinyasr-lib/arm64-v8a/libheyshrijni.so ]; then cp build/tinyasr-lib/arm64-v8a/libheyshrijni.so build/apk-lib/lib/arm64-v8a/; fi
if [ -f build/tinyasr-lib/armeabi-v7a/libheyshrijni.so ]; then cp build/tinyasr-lib/armeabi-v7a/libheyshrijni.so build/apk-lib/lib/armeabi-v7a/; fi
cp build/libs/vosk-android-0.3.47/jni/arm64-v8a/libvosk.so build/apk-lib/lib/arm64-v8a/
cp build/libs/vosk-android-0.3.47/jni/armeabi-v7a/libvosk.so build/apk-lib/lib/armeabi-v7a/
cp build/libs/jna-5.13.0/jni/arm64-v8a/libjnidispatch.so build/apk-lib/lib/arm64-v8a/
cp build/libs/jna-5.13.0/jni/armeabi-v7a/libjnidispatch.so build/apk-lib/lib/armeabi-v7a/
cd build/apk-lib && zip -q -r ../unsigned.apk lib && cd ../..
# v7.46 verify: .so sach me APK ke andar gaya ya nahi — log me
# saaf dikhe, taaki "ban gaya" ka jhootha daava na ho.
echo "=== APK native libs ==="
unzip -l build/unsigned.apk | grep -E 'lib/[^ ]+\.so' || true
if unzip -l build/unsigned.apk | grep -q 'lib/arm64-v8a/libheyshrijni.so'; then
  echo "=== TinyASR .so APK ME HAI (arm64) — phone par pack download hoga ==="
else
  echo "::warning::TinyASR .so APK ME NAHI HAI — wajah: $TINY_WHY"
  echo "=== TinyASR NAHI BANA: $TINY_WHY (app Google/Vosk se chalegi, phone par sach message dikhega) ==="
fi
$BT/zipalign -f -p 4 build/unsigned.apk build/aligned.apk
if [ ! -f debug.keystore ] && [ -n "${KEYSTORE_B64:-}" ]; then
  echo "$KEYSTORE_B64" | base64 -d > debug.keystore
fi
if [ ! -f debug.keystore ]; then
  $JAVA_HOME/bin/keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Hey Shri Debug,O=Prabhu,C=IN" >/dev/null 2>&1
fi
$BT/apksigner sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android \
  --out HeyShri.apk build/aligned.apk
$BT/apksigner verify --verbose HeyShri.apk
$BT/aapt2 dump badging HeyShri.apk | head -5
ls -lh HeyShri.apk; sha256sum HeyShri.apk
