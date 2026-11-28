import os
from fastapi import FastAPI, Request
from fastapi.responses import HTMLResponse
from fastapi.templating import Jinja2Templates
from pydantic import BaseModel
from datetime import datetime

app = FastAPI(title="Python API + Frontend")
templates = Jinja2Templates(directory="templates")

# Armazenamento simples em memória
items = [
    {"id": 1, "mensagem": "Primeiro registro inicial", "timestamp": "2026-01-01T10:00:00"}
]

class ItemCreate(BaseModel):
    mensagem: str

@app.get("/", response_class=HTMLResponse)
async def serve_frontend(request: Request):
    return templates.TemplateResponse("index.html", {"request": request})

@app.get("/api/data")
async def get_data():
    return {
        "status": "sucesso",
        "total": len(items),
        "dados": items
    }

@app.post("/api/data", status_code=201)
async def create_data(item: ItemCreate):
    novo_registro = {
        "id": len(items) + 1,
        "mensagem": item.mensagem,
        "timestamp": datetime.now().isoformat()
    }
    items.append(novo_registro)
    return {
        "status": "criado",
        "confirmacao": "Dados recebidos e armazenados com sucesso!",
        "registro": novo_registro
    }

if __name__ == "__main__":
    import uvicorn
    port = int(os.getenv("PORT", 8000))
    uvicorn.run("app:app", host="0.0.0.0", port=port, reload=False)
