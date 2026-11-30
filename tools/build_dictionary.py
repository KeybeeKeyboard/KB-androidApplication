import math
import os
import sys

from wordfreq import top_n_list, word_frequency, zipf_frequency

LANGUAGES = ("en", "it", "es", "de")
WORD_COUNT = 100000
ZIPF_OFFSET = 9
ZIPF_SCALE = 100
REFERENCE_LANGUAGE = "en"
FOREIGN_TOLERANCE = 0.5
FOREIGN_PENALTY = 2.0
APOSTROPHES = ("'", "’")
OUTPUT_DIRECTORY = os.path.join(os.path.dirname(os.path.abspath(__file__)), os.pardir,
                                "app", "src", "main", "assets", "dictionary")


def normalize(word):
    for apostrophe in APOSTROPHES:
        word = word.replace(apostrophe, "'")
    return word


def is_valid(word):
    return any(character.isalpha() for character in word) and all(
        character.isalpha() or character == "'" for character in word)


def to_zipf(frequency):
    return math.log10(frequency) + ZIPF_OFFSET


def foreign_penalty(word, language, zipf):
    if language == REFERENCE_LANGUAGE:
        return 0.0
    dominance = zipf_frequency(word, REFERENCE_LANGUAGE) - zipf - FOREIGN_TOLERANCE
    return max(0.0, dominance) * FOREIGN_PENALTY


def build(language):
    entries = {}
    for word in top_n_list(language, WORD_COUNT):
        normalized = normalize(word)
        if not is_valid(normalized) or normalized in entries:
            continue
        zipf = to_zipf(word_frequency(word, language))
        entries[normalized] = round((zipf - foreign_penalty(word, language, zipf)) * ZIPF_SCALE)
    path = os.path.join(OUTPUT_DIRECTORY, language + ".txt")
    with open(path, "w", encoding="utf-8", newline="\n") as output:
        for word, zipf in sorted(entries.items(), key=lambda entry: (-entry[1], entry[0])):
            output.write(word + "\t" + str(zipf) + "\n")
    return len(entries)


def main():
    os.makedirs(OUTPUT_DIRECTORY, exist_ok=True)
    for language in LANGUAGES:
        print(language, build(language))
    return 0


if __name__ == "__main__":
    sys.exit(main())
