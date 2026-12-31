# Confirma, com os modelos Vosk verdadeiros, que todas as palavras dos encantamentos existem no vocabulario.
import json, re, sys, urllib.request, zipfile, io, os
from vosk import Model, SetLogLevel
SetLogLevel(-1)
URLS = {"en": "vosk-model-small-en-us-0.15", "pt": "vosk-model-small-pt-0.3", "es": "vosk-model-small-es-0.42", "ja": "vosk-model-small-ja-0.22"}
base = "src/main/resources/assets/voicechat_spells/incantations/"
java = open("src/main/java/com/voicechatspells/magic/Spell.java").read()
english = {}
for line in java.split("\n"):
    m = re.match(r'\s+[A-Z_]+\("([a-z_]+)", "([^"]+)"', line)
    if m:
        english[m.group(1)] = [m.group(2)]
for m in re.finditer(r'\(\s*"([a-z_]+)",\s*"[^"]+",\s*new String\[\]\{([^}]*)\}', java):
    english[m.group(1)] = re.findall(r'"([^"]+)"', m.group(2))
missing_total = 0
for lang, name in URLS.items():
    data = urllib.request.urlopen(f"https://alphacephei.com/vosk/models/{name}.zip").read()
    zipfile.ZipFile(io.BytesIO(data)).extractall("/tmp/models")
    model = Model("/tmp/models/" + name)
    phrases = english if lang == "en" else json.load(open(base + lang + ".json"))
    for spell, forms in phrases.items():
        for form in forms:
            words = [w for w in re.sub(r"[!?.,]", " ", form.lower()).split()]
            bad = [w for w in words if model.vosk_model_find_word(w) < 0]
            if bad:
                missing_total += 1
                print(f"MISSING {lang} {spell} [{form}] {bad}")
    print(f"CHECKED {lang} {len(phrases)}")
print("MISSING_TOTAL", missing_total)
