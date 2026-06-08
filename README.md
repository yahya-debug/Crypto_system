# Crypto Project 1

A Java project that implements and breaks classical ciphers using modern AI-assisted cryptanalysis.

## Ciphers

### Shift (Caesar) Cipher
- **Encryption/Decryption** via `ShiftCryptoSystem` — rotates letters by a fixed key (0–25).
- **Brute-force attack** via `ShiftCipherBreaker` — tries all 26 possible keys, then asks Gemini to pick the readable English result.

### Vigenère Cipher
- **Encryption/Decryption** via `VigenereCipher` — uses a repeating keyword to shift each letter.
- **Kasiski examination** via `KasiskiTest` — identifies repeated trigrams in the ciphertext, computes GCDs of their distances to estimate key length, then uses frequency-analysis dot-product scoring to guess each key letter. Finally asks Gemini to confirm readability and reduces the key to its shortest repeating unit.

### Hill Cipher (3×3)
- **Encryption/Decryption** via `HillCipher` — linear algebra over ℤ₂₆ with 3×3 key matrices. Handles padding with filler letters and requires the key determinant to be coprime with 26.

## Usage

Run `Driver.java`. The menu offers:

```
1 - Hill cipher (encrypt/decrypt/change key)
2 - Kasiski test (break Vigenère cipher)
3 - Break shift cipher
4 - Exit
```

- **Hill cipher** reads/writes `Key.txt`, `Hill_plain.txt`, `Hill_cipher.txt` or accepts terminal input.
- **Kasiski test** encrypts a hardcoded plaintext with key "secret", then breaks it and prints the result.
- **Shift breaker** prompts for ciphertext and prints all 26 candidates + Gemini's choice.

## Files

| File | Purpose |
|------|---------|
| `Driver.java` | Menu-driven CLI entry point |
| `ShiftCryptoSystem.java` | Shift cipher encrypt/decrypt/brute-force |
| `ShiftCipherBreaker.java` | AI-assisted shift cipher breaker |
| `VigenereCipher.java` | Vigenère encrypt/decrypt |
| `KasiskiTest.java` | Kasiski examination + frequency analysis + AI confirmation |
| `HillCipher.java` | 3×3 Hill cipher over ℤ₂₆ |
| `FileOperatoins.java` | File read/write utility |
| `MyObject.java` | Custom generic hash map |

## Dependencies

- Java 11+ (for `java.net.http`).
- Internet access — both breakers call the **Gemini 2.5 Flash** API. (API keys are hardcoded; replace with your own if needed.)

## Notes

- The Hill cipher is fixed at 3×3; the key must be 9 characters long and its determinant must be coprime with 26.
- Non-alphabetic characters are preserved by the shift and Vigenère ciphers but stripped by Kasiski analysis.
