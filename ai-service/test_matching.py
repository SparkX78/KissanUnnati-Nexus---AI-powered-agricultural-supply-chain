import sys
import io
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')

from matching_engine import SemanticMatchingEngine
from ai_assistant import AgriculturalAssistant

def test_engine():
    engine = SemanticMatchingEngine()

    query = "Need 500 kg of high-quality organic tomatoes within 48 hours near Greater Noida."
    req = engine.extract_requirements(query)
    print("Extracted Requirements:", req)
    assert req["commodity"] == "Tomato"
    assert req["requiredQuantity"] == 5.0 # 500 kg = 5 quintals
    assert req["organicRequired"] is True
    assert req["qualityGrade"] == "GRADE_A"
    assert req["preferredLocation"] == "Greater Noida"

    listings = [
        {
            "id": 1,
            "farmerName": "Ramesh Kumar",
            "crop": "Tomato",
            "variety": "Hybrid Red",
            "quantityAvailable": 12.0,
            "unit": "quintal",
            "askingPrice": 1850.0,
            "quality": "GRADE_A",
            "location": "Greater Noida, UP",
            "description": "Farm-fresh organic hybrid tomatoes harvested this morning. Fully certified organic.",
            "certifiedOrganic": True
        },
        {
            "id": 2,
            "farmerName": "Suresh Singh",
            "crop": "Tomato",
            "variety": "Desi",
            "quantityAvailable": 8.0,
            "unit": "quintal",
            "askingPrice": 1600.0,
            "quality": "GRADE_B",
            "location": "Agra, UP",
            "description": "Standard conventional tomato crop.",
            "certifiedOrganic": False
        },
        {
            "id": 3,
            "farmerName": "Manjit Dhillon",
            "crop": "Wheat",
            "variety": "Sharbati",
            "quantityAvailable": 50.0,
            "unit": "quintal",
            "askingPrice": 2400.0,
            "quality": "GRADE_A",
            "location": "Ludhiana, Punjab",
            "description": "Premium wheat grains.",
            "certifiedOrganic": True
        }
    ]

    ranked = engine.match_and_rank(req, listings)
    print(f"\nMatched and ranked {len(ranked)} suppliers:")
    for r in ranked:
        print(f"-> Farmer: {r['farmerName']}, Crop: {r['crop']}, Match Score: {r['matchScore']}, Organic: {r['certifiedOrganic']}")
        print(f"   Reasons: {r['reasons']}")

    assert len(ranked) >= 1
    assert ranked[0]["farmerName"] == "Ramesh Kumar"
    assert ranked[0]["matchScore"] > 80

    # Test Assistant
    assistant = AgriculturalAssistant()
    ans = assistant.answer_query("What is the current mandi rate of wheat?", {
        "marketPrices": [
            {"crop": "Wheat", "variety": "Sharbati", "mandi": "Khanna", "state": "Punjab", "modalPrice": 2385.0, "unit": "quintal"}
        ]
    })
    print("\nAssistant Answer:\n", ans["answer"])
    assert "Khanna" in ans["answer"]
    assert "2385" in ans["answer"]

    print("\nALL AI/ML TESTS PASSED SUCCESSFULLY!")

if __name__ == "__main__":
    test_engine()
