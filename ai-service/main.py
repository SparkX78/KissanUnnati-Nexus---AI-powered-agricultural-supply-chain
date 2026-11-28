from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field
from typing import List, Optional, Dict, Any
from matching_engine import SemanticMatchingEngine
from ai_assistant import AgriculturalAssistant

app = FastAPI(
    title="KisanUnnati AI/ML Procurement & Assistant Service",
    description="FastAPI microservice providing Sentence-Transformers semantic matching, multi-criteria supplier ranking, and platform-grounded AI agricultural assistance.",
    version="1.0.0"
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

matching_engine = SemanticMatchingEngine()
assistant = AgriculturalAssistant()

class InterpretRequest(BaseModel):
    query: str = Field(..., description="Natural language procurement request")

class ProduceListingItem(BaseModel):
    id: Optional[int] = None
    farmerId: Optional[int] = None
    farmerName: Optional[str] = "Farmer"
    crop: str
    variety: Optional[str] = None
    quantityAvailable: float
    unit: Optional[str] = "quintal"
    askingPrice: float
    quality: Optional[str] = "GRADE_A"
    location: Optional[str] = None
    description: Optional[str] = None
    certifiedOrganic: Optional[bool] = False
    availableFrom: Optional[str] = None

class MatchRequest(BaseModel):
    query: str
    commodity: Optional[str] = None
    requiredQuantity: Optional[float] = None
    unit: Optional[str] = "quintal"
    maxBudgetPrice: Optional[float] = None
    qualityGrade: Optional[str] = None
    preferredLocation: Optional[str] = None
    organicRequired: Optional[bool] = False
    listings: List[ProduceListingItem]

class AssistantRequest(BaseModel):
    query: str
    userRole: Optional[str] = "USER"
    marketPrices: Optional[List[Dict[str, Any]]] = []
    activeShipments: Optional[List[Dict[str, Any]]] = []
    listings: Optional[List[Dict[str, Any]]] = []

@app.get("/health")
def health_check():
    return {
        "status": "UP",
        "service": "kisanunnati-ai-service",
        "semanticModel": matching_engine.model_name,
        "sbertLoaded": matching_engine._sbert is not None
    }

@app.post("/api/v1/ai/interpret")
def interpret_query(req: InterpretRequest):
    extracted = matching_engine.extract_requirements(req.query)
    return {
        "success": True,
        "query": req.query,
        "extracted": extracted
    }

@app.post("/api/v1/ai/match-suppliers")
def match_suppliers(req: MatchRequest):
    # If fields are missing from structured payload, extract them from the natural query
    extracted = matching_engine.extract_requirements(req.query)
    combined_req = {
        "commodity": req.commodity or extracted.get("commodity"),
        "requiredQuantity": req.requiredQuantity or extracted.get("requiredQuantity"),
        "unit": req.unit or extracted.get("unit"),
        "maxBudgetPrice": req.maxBudgetPrice,
        "qualityGrade": req.qualityGrade or extracted.get("qualityGrade"),
        "preferredLocation": req.preferredLocation or extracted.get("preferredLocation"),
        "organicRequired": req.organicRequired or extracted.get("organicRequired", False)
    }

    raw_listings = [item.model_dump() for item in req.listings]
    ranked = matching_engine.match_and_rank(combined_req, raw_listings)

    return {
        "requirements": combined_req,
        "totalEvaluated": len(raw_listings),
        "totalMatched": len(ranked),
        "results": ranked
    }

@app.post("/api/v1/ai/assistant")
def chat_assistant(req: AssistantRequest):
    context = {
        "userRole": req.userRole,
        "marketPrices": req.marketPrices,
        "activeShipments": req.activeShipments,
        "listings": req.listings
    }
    response = assistant.answer_query(req.query, context)
    return response

if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="0.0.0.0", port=8000)
