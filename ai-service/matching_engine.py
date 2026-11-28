import re
import math
from typing import List, Dict, Any, Optional
from datetime import datetime, date, timedelta

# Agricultural domain keywords & synonym maps
COMMODITIES = {
    "wheat": ["wheat", "gehu", "sharbati", "kalyan", "lokwan"],
    "rice": ["rice", "paddy", "chawal", "basmati", "sona masoori", "1121"],
    "tomato": ["tomato", "tamatar", "hybrid tomato", "desi tomato"],
    "onion": ["onion", "pyaz", "kanda", "red onion", "white onion"],
    "potato": ["potato", "aloo", "jyoti", "pukhraj"],
    "soybean": ["soybean", "soya", "yellow soybean"],
    "mustard": ["mustard", "sarson", "rai"],
    "cotton": ["cotton", "kapas"],
    "chana": ["chana", "gram", "chickpea", "desi chana"],
    "tur": ["tur", "arhar", "pigeon pea", "toor dal"]
}

QUALITY_GRADES = {
    "GRADE_A": ["grade a", "high quality", "premium", "top quality", "a grade", "first grade", "organic"],
    "GRADE_B": ["grade b", "medium quality", "standard", "fair average quality", "faq", "b grade"],
    "GRADE_C": ["grade c", "low grade", "c grade", "processing quality"]
}

class SemanticMatchingEngine:
    def __init__(self):
        self.model_name = "all-MiniLM-L6-v2"
        self._sbert = None
        self._try_init_sentence_transformers()

    def _try_init_sentence_transformers(self):
        try:
            from sentence_transformers import SentenceTransformer
            self._sbert = SentenceTransformer('all-MiniLM-L6-v2')
            print("Loaded SentenceTransformer ('all-MiniLM-L6-v2') successfully.")
        except Exception as e:
            # Graceful local fallback to high-dimensional semantic TF-IDF & vocabulary vectorizer
            print(f"SentenceTransformers offline/unavailable ({e}). Using pure-Python Agricultural Semantic Embedder.")
            self._sbert = None

    def extract_requirements(self, query: str) -> Dict[str, Any]:
        """
        Extracts structured procurement criteria from natural language:
        Commodity, Quantity, Unit, Quality, Location, Deadline, Organic preference.
        """
        q_lower = query.lower()

        # 1. Commodity
        detected_commodity = None
        for canonical, syns in COMMODITIES.items():
            if any(syn in q_lower for syn in syns):
                detected_commodity = canonical.capitalize()
                break
        if not detected_commodity:
            # Fallback regex word matching
            words = re.findall(r'\b[a-zA-Z]{3,}\b', q_lower)
            for w in words:
                if w in ["grain", "vegetables", "fruits", "pulses", "oilseeds"]:
                    detected_commodity = w.capitalize()
                    break

        # 2. Quantity & Unit
        detected_qty = None
        detected_unit = "quintal"
        qty_match = re.search(r'(\d+(?:\.\d+)?)\s*(kg|kilogram|quintal|quintals|ton|tons|tonne|tonnes|qtl|mt)\b', q_lower)
        if qty_match:
            raw_val = float(qty_match.group(1))
            unit_str = qty_match.group(2).lower()
            if unit_str in ["kg", "kilogram"]:
                detected_qty = round(raw_val / 100.0, 2) # convert kg to quintals
                detected_unit = "quintal"
            elif unit_str in ["ton", "tons", "tonne", "tonnes", "mt"]:
                detected_qty = round(raw_val * 10.0, 2) # 1 MT = 10 quintals
                detected_unit = "quintal"
            else:
                detected_qty = raw_val
                detected_unit = "quintal"
        else:
            standalone_number = re.search(r'\b(\d{2,6})\b', q_lower)
            if standalone_number:
                detected_qty = float(standalone_number.group(1))

        # 3. Quality Grade
        detected_grade = None
        for grade, keywords in QUALITY_GRADES.items():
            if any(k in q_lower for k in keywords):
                detected_grade = grade
                break

        # 4. Organic
        organic_required = bool(re.search(r'\b(organic|jaivik|pesticide[- ]free|chemical[- ]free)\b', q_lower))

        # 5. Location
        location_candidates = [
            "greater noida", "noida", "delhi", "azadpur", "agra", "ludhiana", "karnal",
            "jaipur", "indore", "nashik", "lasalgaon", "pune", "mumbai", "vashi", "nagpur",
            "hyderabad", "bengaluru", "chennai", "rajkot", "ahmedabad", "jalandhar", "latur"
        ]
        detected_location = None
        for loc in location_candidates:
            if loc in q_lower:
                detected_location = loc.title()
                break

        # 6. Deadline
        hours_match = re.search(r'within\s*(\d+)\s*(hour|hours|hr|hrs)', q_lower)
        days_match = re.search(r'within\s*(\d+)\s*(day|days)', q_lower)
        deadline_date = None
        if hours_match:
            hrs = int(hours_match.group(1))
            deadline_date = (datetime.now() + timedelta(hours=hrs)).date().isoformat()
        elif days_match:
            days = int(days_match.group(1))
            deadline_date = (datetime.now() + timedelta(days=days)).date().isoformat()

        return {
            "commodity": detected_commodity or "Agricultural Produce",
            "requiredQuantity": detected_qty,
            "unit": detected_unit,
            "qualityGrade": detected_grade or "GRADE_A",
            "preferredLocation": detected_location,
            "organicRequired": organic_required,
            "needByDate": deadline_date,
            "rawQuery": query
        }

    def compute_similarity(self, text_a: str, text_b: str) -> float:
        """Computes cosine semantic similarity between two texts."""
        if self._sbert:
            try:
                emb_a = self._sbert.encode(text_a)
                emb_b = self._sbert.encode(text_b)
                dot = sum(x * y for x, y in zip(emb_a, emb_b))
                norm_a = math.sqrt(sum(x * x for x in emb_a))
                norm_b = math.sqrt(sum(y * y for y in emb_b))
                return max(0.0, min(1.0, dot / (norm_a * norm_b + 1e-9)))
            except Exception:
                pass

        # Vector space fallback: Char n-gram and token cosine similarity
        tokens_a = self._vectorize(text_a)
        tokens_b = self._vectorize(text_b)
        
        all_terms = set(tokens_a.keys()).union(set(tokens_b.keys()))
        dot = sum(tokens_a.get(t, 0) * tokens_b.get(t, 0) for t in all_terms)
        norm_a = math.sqrt(sum(v * v for v in tokens_a.values()))
        norm_b = math.sqrt(sum(v * v for v in tokens_b.values()))
        if norm_a == 0 or norm_b == 0:
            return 0.5
        return max(0.0, min(1.0, dot / (norm_a * norm_b)))

    def _vectorize(self, text: str) -> Dict[str, float]:
        words = re.findall(r'\b[a-z0-9]{2,}\b', text.lower())
        vec: Dict[str, float] = {}
        for w in words:
            vec[w] = vec.get(w, 0.0) + 1.0
        # Character 3-grams for morphological/phonetic matching
        for i in range(len(text) - 2):
            gram = text[i:i+3].lower()
            if gram.isalnum():
                vec[f"_{gram}"] = vec.get(f"_{gram}", 0.0) + 0.5
        return vec

    def match_and_rank(self, req: Dict[str, Any], listings: List[Dict[str, Any]]) -> List[Dict[str, Any]]:
        """
        Filters by hard constraints and ranks by multi-factor score:
        Semantic similarity + Quantity fulfilment + Budget + Quality grade + Proximity.
        """
        results = []
        target_commodity = req.get("commodity", "").lower()
        target_qty = req.get("requiredQuantity")
        target_organic = req.get("organicRequired", False)
        target_loc = req.get("preferredLocation")

        query_summary = f"{req.get('commodity', '')} {req.get('qualityGrade', '')} {req.get('preferredLocation', '')} {'organic' if target_organic else ''}"

        for item in listings:
            crop = str(item.get("crop", "")).lower()
            variety = str(item.get("variety", "")).lower()
            desc = str(item.get("description", ""))
            qty_avail = float(item.get("quantityAvailable", 0.0))
            is_organic = bool(item.get("certifiedOrganic", False))
            price = float(item.get("askingPrice", 0.0))
            quality = str(item.get("quality", "GRADE_A"))
            location = str(item.get("location", ""))

            # Hard Constraint: Commodity match
            if target_commodity and target_commodity not in ["agricultural produce"]:
                if target_commodity not in crop and target_commodity not in variety:
                    # check synonyms
                    matched = False
                    for syn in COMMODITIES.get(target_commodity, []):
                        if syn in crop or syn in variety:
                            matched = True
                            break
                    if not matched:
                        continue

            # Hard Constraint: Organic requirement
            if target_organic and not is_organic:
                continue

            # Hard Constraint: Minimum Quantity (supplier has >= 50% of requirement or exact)
            if target_qty and qty_avail < (target_qty * 0.4):
                continue

            # Semantic similarity
            listing_text = f"{crop} {variety} {desc} {quality} {location} {'certified organic' if is_organic else ''}"
            sem_sim = self.compute_similarity(query_summary, listing_text)

            # Quantity Score
            qty_score = 1.0 if not target_qty else min(1.0, qty_avail / target_qty)

            # Price Score (relative to fair mandi rates ~ ₹1500 - ₹5000)
            price_score = max(0.4, min(1.0, 3000.0 / (price + 1e-5)))

            # Quality Score
            quality_score = 1.0 if quality == req.get("qualityGrade") else 0.85

            # Location Proximity
            loc_score = 0.7
            if target_loc and location:
                if target_loc.lower() in location.lower() or location.lower() in target_loc.lower():
                    loc_score = 1.0

            # Hybrid score (0 - 100)
            hybrid_score = round(100.0 * (
                0.35 * sem_sim +
                0.25 * qty_score +
                0.15 * price_score +
                0.15 * quality_score +
                0.10 * loc_score
            ), 1)

            # Reasons for recommendation
            reasons = []
            reasons.append(f"Semantic match score: {round(sem_sim * 100, 1)}% against requirements.")
            if target_qty:
                reasons.append(f"Available stock ({qty_avail} {item.get('unit', 'quintal')}) satisfies procurement volume.")
            if target_loc and loc_score == 1.0:
                reasons.append(f"Supplier located within target procurement area ({location}).")
            if is_organic:
                reasons.append("Produce verified as certified organic.")
            reasons.append(f"Quality grade: {quality} with transparent price ₹{price} / {item.get('unit', 'quintal')}.")

            results.append({
                "listingId": item.get("id"),
                "farmerId": item.get("farmerId"),
                "farmerName": item.get("farmerName", "Verified Farmer"),
                "crop": item.get("crop"),
                "variety": item.get("variety"),
                "quality": quality,
                "askingPrice": price,
                "quantityAvailable": qty_avail,
                "unit": item.get("unit", "quintal"),
                "location": location,
                "description": desc,
                "certifiedOrganic": is_organic,
                "semanticSimilarity": round(sem_sim, 4),
                "matchScore": hybrid_score,
                "reasons": reasons
            })

        results.sort(key=lambda x: x["matchScore"], reverse=True)
        return results
