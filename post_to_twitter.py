import sys
import webbrowser
import urllib.parse

def post_tweet(message):
    encoded_text = urllib.parse.quote(message)
    url = f"https://x.com/intent/post?text={encoded_text}"
    webbrowser.open(url)
    print("Janela do navegador aberta com o rascunho pronto a publicar!")

if __name__ == "__main__":
    if len(sys.argv) > 1:
        post_tweet(sys.argv[1])
    else:
        print("Erro: Passa o texto do tweet como argumento entre aspas.")