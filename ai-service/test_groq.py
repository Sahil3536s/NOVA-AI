"""
Quick test script to verify Groq API key and .env loading.
Run from the ai-service folder with venv active:
  python test_groq.py
"""

import os
from dotenv import load_dotenv

# Load .env file
load_dotenv()

api_key = os.getenv("LLM_API_KEY", "")
model   = os.getenv("LLM_MODEL", "llama-3.3-70b-versatile")

print(f"Key loaded  : {api_key[:8]}...{api_key[-4:]} (length={len(api_key)})")
print(f"Model loaded: {model}")
print()

if not api_key or api_key == "your_groq_api_key_here":
    print("ERROR: LLM_API_KEY is not set in .env file!")
    exit(1)

if not api_key.startswith("gsk_"):
    print(f"WARNING: Key does not start with gsk_ — got: {api_key[:6]}")

print("Calling Groq API...")
try:
    from groq import Groq
    client = Groq(api_key=api_key)
    response = client.chat.completions.create(
        model=model,
        messages=[{"role": "user", "content": "Say: NOVA is working!"}],
        max_tokens=50,
    )
    print("SUCCESS! Response:", response.choices[0].message.content)
except Exception as e:
    print(f"FAILED: {type(e).__name__}: {e}")
