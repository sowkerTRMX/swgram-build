# swgram rebrand: python3 apply.py <exteraGram_dir> [post]
import sys, re, json, shutil, pathlib
R = pathlib.Path(sys.argv[1]); B = pathlib.Path(__file__).parent; T = R/'TMessagesProj'; PKG = 'com.swgram.messenger'
if len(sys.argv) > 2:  # after generateAppIcons: launcher names per icon
    m = T/'src/main/AndroidManifest-appicons.xml'; s = m.read_text()
    for comp, label in json.load(open(B/'labels.json')).items():
        s = s.replace(f'android:name="{PKG}.{comp}"', f'android:name="{PKG}.{comp}"\n            android:label="{label}"')
    m.write_text(s); sys.exit()
g = R/'gradle.properties'; g.write_text(re.sub(r'APP_PACKAGE=.*', f'APP_PACKAGE={PKG}', g.read_text()).replace('-Xmx8192M', '-Xmx6g'))
j = T/'google-services.json'; j.write_text(j.read_text().replace('com.exteragram.messenger', PKG))
x = T/'src/main/res/values/extera.xml'; x.write_text(x.read_text().replace('name="exteraAppName" translatable="false">exteraGram<', 'name="exteraAppName" translatable="false">swgram<'))
shutil.rmtree(T/'appicons'); shutil.copytree(B/'appicons', T/'appicons')
shutil.copytree(B/'res', T/'src/main/res', dirs_exist_ok=True)
print('swgram branding applied ->', PKG)
