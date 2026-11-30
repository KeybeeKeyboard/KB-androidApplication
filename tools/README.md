# tools

## build_dictionary.py

Generates `app/src/main/assets/dictionary/<language>.txt` (`word<TAB>zipf×100`, most frequent first) from wordfreq.

```
python3 -m venv /tmp/wordfreq-venv
/tmp/wordfreq-venv/bin/pip install wordfreq==3.1.1
/tmp/wordfreq-venv/bin/python tools/build_dictionary.py
```

The generated files are CC BY-SA 4.0: see `app/src/main/assets/dictionary/NOTICE`.
