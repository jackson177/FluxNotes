#!/bin/bash
set -eu
p=sdk/android-35/android.jar
t=sdk/android-14
mkdir -p out/classes
java -jar sdk/ecj.jar -proc:none -8 -cp "$p" -d out/classes src/studio/flux/notes/Main.java
"$t/d8" --min-api 26 --lib "$p" --output out out/classes/studio/flux/notes/*.class
"$t/aapt2" compile --dir res -o out/res.zip
"$t/aapt2" link -I "$p" --manifest AndroidManifest.xml -A assets -o out/base.apk out/res.zip
(cd out && zip -q base.apk classes.dex)
"$t/zipalign" -f 4 out/base.apk out/aligned.apk
"$t/apksigner" sign --ks signing.p12 --ks-pass file:pass --out FluxNotes-1.4.1.apk out/aligned.apk
"$t/apksigner" verify --verbose FluxNotes-1.4.1.apk
"$t/aapt" dump badging FluxNotes-1.4.1.apk | head -8
