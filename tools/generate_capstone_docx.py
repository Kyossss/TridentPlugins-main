from __future__ import annotations

from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.shared import Pt


def main() -> None:
    out_path = r"d:\Downloads\Capstone_Proposal_Ibong_Adarna_Minecraft_Chapter1-2.docx"

    doc = Document()

    normal = doc.styles["Normal"]
    normal.font.name = "Times New Roman"
    normal.font.size = Pt(12)

    title = doc.add_paragraph()
    tr = title.add_run(
        'Development of a Linear Story-Driven Minecraft Questline Inspired by "Ibong Adarna"\n'
    )
    tr.bold = True
    tr.font.size = Pt(14)
    title.alignment = WD_ALIGN_PARAGRAPH.CENTER

    def add_heading(text: str) -> None:
        p = doc.add_paragraph(text)
        p.runs[0].bold = True

    ch1 = doc.add_paragraph("Chapter I: Introduction")
    ch1.runs[0].bold = True

    add_heading("Introduction")
    doc.add_paragraph(
        "Minecraft is widely recognized as a sandbox game that supports open-ended play; however, players "
        "in multiplayer servers can still disengage when progression lacks clear goals, when activities feel "
        "repetitive, or when the experience provides limited narrative direction. In response, many servers "
        "implement guided content such as questlines, scripted encounters, and custom mechanics to provide "
        "structure, challenge, and a sense of purpose.\n\n"
        'This capstone proposes the development of a linear, story-driven questline in Minecraft inspired by '
        'the Filipino epic "Ibong Adarna." Key narrative elements—journey, warnings, trials, betrayal, and '
        'resolution—will be translated into interactive gameplay through quests, dialogue-driven progression, '
        'staged encounters, and lore-consistent mechanics (e.g., petrification and multi-phase "song" debuffs). '
        "The project also positions the questline as a form of cultural preservation by presenting Philippine "
        "folklore in an interactive medium accessible to digitally native audiences. The study will evaluate "
        "whether a culturally inspired, narratively structured experience can strengthen player engagement by "
        "improving immersion, motivation to continue, and satisfaction with the gameplay journey."
    )

    add_heading("Project Context")
    doc.add_paragraph(
        "Many Minecraft servers emphasize open-ended activities (resource gathering, building, PvE/PvP) and "
        "may not consistently deliver a cohesive narrative experience. Players who prefer story and directed "
        "progression may disengage when objectives are unclear, while new or casual players may struggle to "
        "understand what to do next without guidance.\n\n"
        "By implementing a linear questline aligned with a familiar Filipino narrative, this project aims to "
        "provide: (a) clear progression via a quest journal/quest tracker, (b) contextual motivation through "
        "story-driven objectives, (c) curated difficulty through phased encounters, and (d) culturally rooted "
        "content that may support cultural appreciation and preservation through interactive media."
    )

    add_heading("Capstone Project Questions")
    questions = [
        "How can a linear story-driven questline in Minecraft affect player engagement "
        "(e.g., perceived immersion, enjoyment, motivation to continue, and satisfaction)?",
        "How do narrative elements (dialogue, cutscenes, and story progression) influence the player's sense "
        "of purpose and continuity while playing?",
        'How do custom gameplay mechanics (e.g., petrification and multi-phase "song" debuffs) influence '
        "perceived challenge and engagement?",
        'How does integrating a Filipino cultural narrative ("Ibong Adarna") affect players\' appreciation of '
        "the story and overall experience?",
    ]
    for q in questions:
        doc.add_paragraph(q, style="List Number")

    add_heading("Objectives of the Project")
    doc.add_paragraph("General Objective").runs[0].bold = True
    doc.add_paragraph(
        'To develop and evaluate a linear, story-driven Minecraft questline inspired by "Ibong Adarna" that '
        "enhances player engagement through interactive storytelling and custom gameplay mechanics."
    )

    doc.add_paragraph("Specific Objectives").runs[0].bold = True
    objectives = [
        "Design a quest structure that follows fixed narrative progression "
        "(sick king → journey → warnings → Bundok Tabor → Adarna encounter → betrayal → return → resolution).",
        "Implement interactive storytelling components such as NPC dialogue, guided objectives, and quest "
        "tracking/journaling.",
        'Develop an "Ibong Adarna" major encounter featuring multi-phase mechanics (e.g., "Seven Songs" debuff '
        "phases).",
        "Implement a lore-consistent petrification mechanic that reinforces narrative tension and unique "
        "gameplay.",
        "Conduct user evaluation to measure perceived engagement, immersion, and satisfaction after completing "
        "the questline.",
    ]
    for o in objectives:
        doc.add_paragraph(o, style="List Bullet")

    add_heading("Scope, Limitations, and Delimitations of the Project")
    doc.add_paragraph("Scope").runs[0].bold = True
    doc.add_paragraph(
        'The project covers the development of a single linear questline experience inspired by "Ibong Adarna" '
        "within Minecraft. It includes quest flow, dialogue/NPC guidance, exploration pathing, a boss encounter, "
        "and custom mechanics (song debuffs and petrification), plus a player evaluation phase."
    )

    doc.add_paragraph("Limitations").runs[0].bold = True
    doc.add_paragraph(
        "Evaluation results may be influenced by sample size, player familiarity with Minecraft, and "
        "hardware/network conditions. The implementation is constrained by available Minecraft server tooling, "
        "which may limit the complexity of cutscenes and animations. Findings will focus on engagement outcomes "
        "within the developed questline and may not generalize to all Minecraft server types or player "
        "demographics."
    )

    doc.add_paragraph("Delimitations").runs[0].bold = True
    doc.add_paragraph(
        "The questline is linear by design; extensive branching narratives are not the primary focus. The "
        "adaptation prioritizes key story beats suitable for gameplay and is not intended as a complete literary "
        "retelling. The evaluation emphasizes player engagement rather than academic learning outcomes."
    )

    add_heading("Review of Related Literature")
    doc.add_paragraph("International Literature").runs[0].bold = True
    international_sources = [
        "Sailer, M., & Homner, L. (2020). The gamification of learning: A meta-analysis. Educational Psychology "
        "Review, 32, 77–112. https://doi.org/10.1007/s10648-019-09498-w",
        "Kreminski, M., Dickinson, M., Osborn, J., Summerville, A., & Mateas, M. (2020). Why Are We Like This?: "
        "The AI architecture of a co-creative storytelling game. In Proceedings of the 15th International "
        "Conference on the Foundations of Digital Games (FDG 2020).",
        "Smith, A. M., Anderson, M., Mateas, M., & Wardrip-Fruin, N. (2017). Deriving quests from open world "
        "mechanics. In Proceedings of the 12th International Conference on the Foundations of Digital Games "
        "(FDG 2017).",
        "Wang, X., Zhang, Y., & Chen, J. (2021). Extending 3D-GIS district models and BIM-based building models "
        "into a computer gaming environment for cultural heritage conservation workflow. Applied Sciences, 11(5), "
        "2101. https://doi.org/10.3390/app11052101",
    ]
    for c in international_sources:
        doc.add_paragraph(c, style="List Number")

    doc.add_paragraph("Local Literature (Philippines)").runs[0].bold = True
    local_sources = [
        "Casano, J. D. L., & Rodrigo, M. M. T. (2022). A comparative assessment of US and PH learner traversals "
        "and in-game observations within Minecraft. In M. M. Rodrigo, N. Matsuda, A. I. Cristea, & V. Dimitrova "
        "(Eds.), Artificial Intelligence in Education: Posters and Late Breaking Results, Workshops and Tutorials, "
        "Industry and Innovation Tracks, Practitioners’ and Doctoral Consortium (AIED 2022) (Lecture Notes in "
        "Computer Science, Vol. 13356, pp. 267–270). Springer. https://doi.org/10.1007/978-3-031-11647-6_49",
        "Tablatin, C. L. S., Casano, J. D. L., & Rodrigo, M. M. T. (2023). Using Minecraft to cultivate student "
        "interest in STEM. Frontiers in Education, 8, Article 1127984. https://doi.org/10.3389/feduc.2023.1127984",
        "Vidal, E. C. E., Jr., Ty, J. F., Caluya, N. R., & Rodrigo, M. M. T. (2019). MAGIS: Mobile augmented-reality "
        "games for instructional support. Interactive Learning Environments, 27(7), 895–907. "
        "https://doi.org/10.1080/10494820.2018.1504305",
        "Bautista, J. T. B., Vizmanos, A. J. H., Sta Maria, R. A., & Mercado, J. T., Jr. (n.d.). Ijuanderer: An "
        "augmented reality-based gamified local tourism and cultural heritage promotion and preservation. IOER "
        "International Multidisciplinary Research Journal. https://doi.org/10.54476/s260287",
        "Centeno, C. J., Masangkay, M. T., Mendoza, H. R. S., Mercado, M. A. S., Nulud, M. G. D., & Pacheco, "
        "M. S. I. (2023). KaSAYSAYan: The integration of Philippine history as an interactive and informative "
        "mobile game application using Unity game engine. World Journal of Advanced Research and Reviews, 18(3), "
        "543–548. https://doi.org/10.30574/wjarr.2023.18.3.1105",
    ]
    for c in local_sources:
        doc.add_paragraph(c, style="List Number")

    add_heading("Theoretical/Conceptual Framework")
    doc.add_paragraph("Theoretical Framework").runs[0].bold = True
    doc.add_paragraph(
        "Flow Theory supports balancing challenge and skill through phased encounters and progressive difficulty. "
        "The Mechanics–Dynamics–Aesthetics (MDA) framework supports mapping implemented mechanics (quests, debuffs, "
        "petrification) to experiential outcomes (challenge, immersion, narrative tension). Cultural heritage "
        "serious games literature supports the use of interactive storytelling and game mechanics to encourage "
        "cultural appreciation and preservation."
    )

    doc.add_paragraph("Conceptual Framework").runs[0].bold = True
    doc.add_paragraph(
        'Inputs: linear quest structure; interactive storytelling (NPC dialogue, guided objectives, quest journal); '
        'custom mechanics (petrification and "Seven Songs" debuffs); and culturally grounded narrative elements '
        'from "Ibong Adarna."\n'
        "Process: clear goals and feedback support motivation; story context supports immersion; mechanic novelty "
        "and tuned challenge support enjoyment; cultural narrative supports appreciation and meaning.\n"
        "Outputs: higher perceived engagement (immersion, enjoyment, motivation), stronger satisfaction with "
        "progression/completion, and positive perception of cultural storytelling integration."
    )

    ch2 = doc.add_paragraph("\nChapter II: Methodology")
    ch2.runs[0].bold = True

    add_heading("Proposed Methodology")
    doc.add_paragraph(
        "This capstone will follow a development-and-evaluation approach consisting of (1) iterative questline "
        "design and implementation and (2) user evaluation to assess engagement outcomes and cultural appreciation."
    )

    doc.add_paragraph("1. Design and Development Phase").runs[0].bold = True
    for s in [
        'Narrative adaptation: convert key "Ibong Adarna" story beats into a linear quest progression suitable for gameplay.',
        "Quest system design: define quest triggers, checkpoints, NPC dialogue states, rewards, and failure states to prevent soft-locks.",
        'Mechanics implementation: build quest tracking/journal, the Adarna boss encounter with multi-phase "Seven Songs," and a petrification mechanic linked to encounter behavior.',
        "Internal playtesting: verify clarity, difficulty curve, stability, and completion flow.",
    ]:
        doc.add_paragraph(s, style="List Bullet")

    doc.add_paragraph("2. Evaluation Phase (User Testing)").runs[0].bold = True
    for s in [
        "Participants: Minecraft players with varying experience levels (based on availability).",
        "Procedure: participants complete the questline (or defined segments) and answer post-play questionnaires and brief open-ended prompts.",
        'Measures: immersion, enjoyment, motivation to continue, satisfaction with progression, perceived challenge/fairness, and cultural appreciation of the "Ibong Adarna" inspiration.',
        "Analysis: descriptive statistics for scaled items; thematic coding for open-ended responses; optional use of gameplay logs (completion time and failure counts per phase) if available and ethically collected.",
    ]:
        doc.add_paragraph(s, style="List Bullet")

    doc.save(out_path)
    print(out_path)


if __name__ == "__main__":
    main()

