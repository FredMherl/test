# Veilbreaker - Anti-Xray Auditor (Minecraft 26.4.1, Fabric, client only)

STATUS: source only. It has NOT been compiled against Minecraft or tested in game.

## 1. Build the JAR (free, in your browser)
1. Unzip this project.
2. Create a GitHub account, then a new repository.
3. "uploading an existing file": drag in everything INSIDE the veilbreaker folder, then Commit.
4. Make sure `.github/workflows/build.yml` was uploaded (macOS hides it: press Cmd+Shift+. to show).
   If missing: Add file > Create new file, name it `.github/workflows/build.yml`, paste its contents.
5. Open the Actions tab > build. Wait for it to finish.
   Green: download "veilbreaker-jar" at the bottom and unzip it to get veilbreaker-1.0.0.jar.
   Red: copy the error lines and send them to Claude to fix.

(Alternative: install JDK 25 and run `gradlew.bat build`; the JAR appears in build/libs.)

## 2. Install
1. In PineconeMC, use a Fabric instance: Minecraft 26.4.1, Loader 0.20.1.
2. Put veilbreaker-1.0.0.jar AND Fabric API (0.170.0+26.4.1 or newer for 26.4.1) in its mods folder.
3. Join your server, press O, press Scan.

Change the key in Options > Controls > Key Binds > Veilbreaker.
Reports: config/veilbreaker/reports/ inside the instance folder.

## 3. Test properly
- Use an account with no OP and no antixray.bypass permission.
- Confirm AntiXray on the server is a build for 26.4.x and the world is `enabled = true` in antixray.toml.
- Rejoin after changing the server config, so chunks are re-sent.
- Ground truth: note the scan, then compare with what you actually find when mining, or compare
  with a copy of the world where AntiXray is off (same position and radius).

## Reading results
- Exposed: ore touching a see-through block. Players can normally see these anyway.
- Buried: fully enclosed ore. Mode 1 should leave few or none; modes 2/3 produce many decoys.
  A buried ore alone does not prove real or fake. A disabled anti-xray also shows buried ores.
- Edge: a neighbouring chunk was not loaded, so it could not be classified.
- Stone/deepslate: whether it hides an ore cannot be determined.
- The verdict is a rough heuristic, not proof. Above maxBlockHeight nothing is obfuscated.
- "Loaded chunks" and scan radius are limited by the server view distance.
