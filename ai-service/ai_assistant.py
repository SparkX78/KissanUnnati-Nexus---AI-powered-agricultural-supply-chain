import os
import json
from typing import Dict, Any, List

class AgriculturalAssistant:
    def __init__(self):
        self.openai_key = os.getenv("OPENAI_API_KEY", "")
        self.gemini_key = os.getenv("GEMINI_API_KEY", "")
        self.ollama_url = os.getenv("OLLAMA_BASE_URL", "http://localhost:11434")

    def answer_query(self, query: str, context: Dict[str, Any]) -> Dict[str, Any]:
        """
        Answers agricultural questions using REAL platform context.
        context includes:
        - marketPrices: List of current mandi rates
        - activeShipments: List of shipment status records
        - listings: Available produce listings
        - userRole: FARMER, BUYER, LOGISTICS_PARTNER, ADMIN
        """
        q_lower = query.lower()

        # Check for market price inquiry
        if any(w in q_lower for w in ["price", "mandi", "rate", "bhav", "cost"]):
            return self._handle_price_inquiry(query, context.get("marketPrices", []))

        # Check for shipment / tracking inquiry
        if any(w in q_lower for w in ["shipment", "track", "delivery", "transit", "truck", "order"]):
            return self._handle_shipment_inquiry(query, context.get("activeShipments", []))

        # Check for supplier / crop discovery
        if any(w in q_lower for w in ["farmer", "supplier", "produce", "crop", "buy", "stock"]):
            return self._handle_produce_inquiry(query, context.get("listings", []))

        # General platform / logistics guidance
        return self._handle_general_guidance(query, context)

    def _handle_price_inquiry(self, query: str, prices: List[Dict[str, Any]]) -> Dict[str, Any]:
        q_lower = query.lower()
        matched_prices = []
        for p in prices:
            crop = str(p.get("crop", "")).lower()
            mandi = str(p.get("mandi", "")).lower()
            state = str(p.get("state", "")).lower()
            if crop in q_lower or mandi in q_lower or state in q_lower:
                matched_prices.append(p)

        if not matched_prices and prices:
            matched_prices = prices[:3]

        if not matched_prices:
            return {
                "answer": "No market price records are currently loaded for that commodity in the database.",
                "data": [],
                "source": "Platform Database (AGMARKNET)"
            }

        lines = ["Here are the genuine prevailing market rates from our AGMARKNET database:"]
        for p in matched_prices[:5]:
            modal = p.get("modalPrice") or p.get("price")
            min_p = p.get("minPrice")
            max_p = p.get("maxPrice")
            range_info = f" (Min: ₹{min_p}, Max: ₹{max_p})" if min_p and max_p else ""
            lines.append(f"• **{p.get('crop')}** ({p.get('variety', 'Standard')}) at {p.get('mandi')}, {p.get('state')}: **₹{modal} / {p.get('unit', 'quintal')}**{range_info}.")

        return {
            "answer": "\n".join(lines),
            "data": matched_prices,
            "source": "Platform Database (AGMARKNET)"
        }

    def _handle_shipment_inquiry(self, query: str, shipments: List[Dict[str, Any]]) -> Dict[str, Any]:
        if not shipments:
            return {
                "answer": "You currently have no active shipments in transit. Once a procurement order is confirmed and dispatched, live milestone updates and road transit estimates will appear here.",
                "data": [],
                "source": "Logistics Dispatch Engine"
            }

        lines = [f"Found {len(shipments)} shipment record(s) on file:"]
        for s in shipments:
            ref = s.get("referenceNumber", s.get("id"))
            status = s.get("status")
            origin = s.get("origin")
            dest = s.get("destination")
            lines.append(f"• **Shipment #{ref}**: Currently **{status}** from *{origin}* to *{dest}* (Assigned to {s.get('logisticsPartner', 'Logistics Partner')}).")

        return {
            "answer": "\n".join(lines),
            "data": shipments,
            "source": "Logistics Tracking Service"
        }

    def _handle_produce_inquiry(self, query: str, listings: List[Dict[str, Any]]) -> Dict[str, Any]:
        if not listings:
            return {
                "answer": "There are currently no matching produce listings active in your area. Farmers can list produce via the Farmer Dashboard.",
                "data": [],
                "source": "Agricultural Marketplace Database"
            }

        lines = ["Active produce listings verified in our marketplace:"]
        for item in listings[:4]:
            lines.append(f"• **{item.get('crop')}** ({item.get('variety', 'Standard')}): {item.get('quantityAvailable')} {item.get('unit', 'quintal')} available from {item.get('farmerName', 'Farmer')} at ₹{item.get('askingPrice')} / {item.get('unit', 'quintal')} in {item.get('location', 'N/A')}.")

        return {
            "answer": "\n".join(lines),
            "data": listings[:4],
            "source": "Produce Marketplace"
        }

    def _handle_general_guidance(self, query: str, context: Dict[str, Any]) -> Dict[str, Any]:
        role = context.get("userRole", "USER")
        return {
            "answer": f"Welcome to **KisanUnnati Nexus**. As a **{role}**, you can:\n"
                      f"1. **Procurement**: Search crop listings and get AI-matched supplier recommendations based on semantic specs.\n"
                      f"2. **Market Prices**: View genuine commodity rates from AGMARKNET and 7-day ML price forecasts.\n"
                      f"3. **Logistics**: Optimize freight corridors with Dijkstra shortest-path highway routing and Leaflet maps.\n"
                      f"4. **Shipment Tracking**: Monitor real order lifecycle milestones from order placement to final delivery.",
            "data": {},
            "source": "KisanUnnati Agricultural Knowledge Base"
        }
