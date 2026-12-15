# Prüft grob, ob jede Bedienzeile aus legacy(OLD_FIGHT/OVERVIEW/UI) im Menü (items) erreichbar ist.
# Aufruf im Projektordner: python3 tools/check_menu.py  – Ausgabe = vermutlich unsichtbare Zeilen (Fehlalarme möglich).
import re,sys
s=open('src/main/java/dev/blazeutils/gui/SettingsScreen.java').read()
a=s.index('private List<Item> legacy(int cat)')
body=s[a:]
# split cases at top-level "\t\t\tcase N -> {"
body=body.replace('\n\t\t\tdefault -> {','\n\t\t\tcase 10 -> {',1)
parts=re.split(r'\n\t\t\tcase (\d+) -> \{',body)
cases={}
for i in range(1,len(parts),2):
    cases[int(parts[i])]=parts[i+1]
tok=re.compile(r'(header|feature|toggle|cycle|button|input|group|fold|more)\(\s*(?:[a-zA-Z_.]+,\s*)?(?:"([A-Z0-9a-z]+)",\s*)?"((?:[^"\\]|\\.)*)"')
def items(c):
    out=[];h=None
    for m in tok.finditer(cases[c]):
        kind=m.group(1); lab=m.group(3)
        if kind=='feature': lab=m.group(3)
        if kind=='header': h=lab; continue
        out.append((h,kind,lab))
    return out
names={0:'OVERVIEW',1:'FIGHT',6:'UI'}
it=s[s.index('private List<Item> items(int page, int t)'):a]
picks=set(re.findall(r'"((?:[^"\\]|\\.)*)"',' '.join(re.findall(r'pick\([a-z]+,([^;]*)\)\)',it))))
secs=re.findall(r'section\(([a-z]+), "([^"]*)"\)',it)
arr=re.findall(r'new String\[\]\{([^}]*)\}\) l\.addAll\(section\(([a-z]+), [a-z]+\)\)',it)
var={'f':1,'o':0,'ui':6,'h':10}
secset={(var[v],p) for v,p in secs}
for lst,v in arr:
    for p in re.findall(r'"([^"]*)"',lst): secset.add((var[v],p))
# addSounds
ads=s[s.index('private void addSounds') if 'private void addSounds' in s else s.index('void addSounds'):]
ads=ads[:ads.index('\n\t}\n')]
picks|=set(re.findall(r'"((?:[^"\\]|\\.)*)"',' '.join(re.findall(r'pick\([a-z]+,([^;]*)\)\)',ads))))
for c,n in names.items():
    for h,k,lab in items(c):
        if lab in picks: continue
        if any(cc==c and h and h.startswith(p) for cc,p in secset): continue
        if c==0 and h is None: continue  # intro
        print(n,'|',h,'|',k,'|',lab)
