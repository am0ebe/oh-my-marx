# ⚡ R8 rules 4 th release build (#693) — th libs bring their own (Room · WorkManager · Media3 · kotlinx.serialization · Compose)

# names stay: open source = nothing 2 hide · a crash trace fr a friend's fon reads as th source · th baseline profile
# (src/main/baseline-prof.txt) names classes as th source does
-dontobfuscate

# line numbers i stack traces
-keepattributes SourceFile,LineNumberTable

# th app does no reflection + looks up no resource by name (grep getIdentifier · Class.forName = 0 @1224) ➡ no keep rules
# of its own · add 1 here th day that changes, w th reason
