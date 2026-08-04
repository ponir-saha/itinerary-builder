from pathlib import Path

from reportlab.lib import colors
from reportlab.lib.enums import TA_LEFT, TA_CENTER
from reportlab.lib.pagesizes import landscape, letter
from reportlab.lib.styles import ParagraphStyle, getSampleStyleSheet
from reportlab.lib.units import inch
from reportlab.platypus import (
    Image,
    KeepTogether,
    PageBreak,
    Paragraph,
    SimpleDocTemplate,
    Spacer,
    Table,
    TableStyle,
)


ROOT = Path(__file__).resolve().parents[1]
PORTFOLIO_DIR = ROOT / "output" / "portfolio"
PDF_DIR = ROOT / "output" / "pdf"
PDF_DIR.mkdir(parents=True, exist_ok=True)
OUTPUT = PDF_DIR / "itinerary-builder-upwork-portfolio.pdf"

PAGE_W, PAGE_H = landscape(letter)
MARGIN = 0.58 * inch
CONTENT_W = PAGE_W - (2 * MARGIN)
NAVY = colors.HexColor("#111827")
INK = colors.HexColor("#172033")
MUTED = colors.HexColor("#5E6B7A")
TEAL = colors.HexColor("#2D7B78")
TEAL_LIGHT = colors.HexColor("#DCEEEB")
GOLD = colors.HexColor("#B78044")
LIGHT_BG = colors.HexColor("#F3F6F8")
WHITE = colors.white
LINE = colors.HexColor("#DDE4E8")


styles = getSampleStyleSheet()
styles.add(
    ParagraphStyle(
        name="CoverKicker",
        parent=styles["Normal"],
        fontName="Helvetica-Bold",
        fontSize=10,
        leading=14,
        textColor=TEAL_LIGHT,
        spaceAfter=16,
        letterSpacing=1.2,
    )
)
styles.add(
    ParagraphStyle(
        name="CoverTitle",
        parent=styles["Title"],
        fontName="Helvetica-Bold",
        fontSize=30,
        leading=35,
        textColor=WHITE,
        alignment=TA_LEFT,
        spaceAfter=14,
    )
)
styles.add(
    ParagraphStyle(
        name="CoverSubtitle",
        parent=styles["Normal"],
        fontName="Helvetica",
        fontSize=14,
        leading=20,
        textColor=colors.HexColor("#D8E3EA"),
        spaceAfter=20,
    )
)
styles.add(
    ParagraphStyle(
        name="CoverMeta",
        parent=styles["Normal"],
        fontName="Helvetica-Bold",
        fontSize=10,
        leading=15,
        textColor=WHITE,
    )
)
styles.add(
    ParagraphStyle(
        name="SectionKicker",
        parent=styles["Normal"],
        fontName="Helvetica-Bold",
        fontSize=8,
        leading=11,
        textColor=GOLD,
        letterSpacing=0.9,
        spaceAfter=5,
    )
)
styles.add(
    ParagraphStyle(
        name="SectionTitle",
        parent=styles["Heading1"],
        fontName="Helvetica-Bold",
        fontSize=21,
        leading=25,
        textColor=INK,
        spaceAfter=10,
    )
)
styles.add(
    ParagraphStyle(
        name="SubTitle",
        parent=styles["Heading2"],
        fontName="Helvetica-Bold",
        fontSize=12,
        leading=15,
        textColor=INK,
        spaceAfter=5,
    )
)
styles.add(
    ParagraphStyle(
        name="Body",
        parent=styles["BodyText"],
        fontName="Helvetica",
        fontSize=9.6,
        leading=14,
        textColor=MUTED,
        spaceAfter=7,
    )
)
styles.add(
    ParagraphStyle(
        name="SmallBody",
        parent=styles["BodyText"],
        fontName="Helvetica",
        fontSize=8.5,
        leading=12,
        textColor=MUTED,
        spaceAfter=3,
    )
)
styles.add(
    ParagraphStyle(
        name="MetricValue",
        parent=styles["Normal"],
        fontName="Helvetica-Bold",
        fontSize=18,
        leading=21,
        textColor=TEAL,
    )
)
styles.add(
    ParagraphStyle(
        name="MetricLabel",
        parent=styles["Normal"],
        fontName="Helvetica",
        fontSize=8.3,
        leading=11,
        textColor=MUTED,
    )
)
styles.add(
    ParagraphStyle(
        name="Caption",
        parent=styles["Normal"],
        fontName="Helvetica",
        fontSize=8.6,
        leading=12,
        textColor=MUTED,
        spaceBefore=6,
    )
)
styles.add(
    ParagraphStyle(
        name="CardTitle",
        parent=styles["Heading3"],
        fontName="Helvetica-Bold",
        fontSize=10.5,
        leading=13,
        textColor=INK,
        spaceAfter=5,
    )
)
styles.add(
    ParagraphStyle(
        name="CopyLabel",
        parent=styles["Normal"],
        fontName="Helvetica-Bold",
        fontSize=8,
        leading=10,
        textColor=GOLD,
        letterSpacing=0.7,
        spaceAfter=3,
    )
)
styles.add(
    ParagraphStyle(
        name="CopyText",
        parent=styles["Normal"],
        fontName="Helvetica",
        fontSize=9,
        leading=13,
        textColor=INK,
        spaceAfter=8,
    )
)
styles.add(
    ParagraphStyle(
        name="PortfolioBullet",
        parent=styles["BodyText"],
        fontName="Helvetica",
        fontSize=9.2,
        leading=13,
        leftIndent=10,
        firstLineIndent=-8,
        textColor=MUTED,
        spaceAfter=3,
    )
)


def p(text, style="Body"):
    return Paragraph(text, styles[style])


def card(flowables, width):
    table = Table([[flowables]], colWidths=[width])
    table.setStyle(
        TableStyle(
            [
                ("BACKGROUND", (0, 0), (-1, -1), WHITE),
                ("BOX", (0, 0), (-1, -1), 0.5, LINE),
                ("LEFTPADDING", (0, 0), (-1, -1), 13),
                ("RIGHTPADDING", (0, 0), (-1, -1), 13),
                ("TOPPADDING", (0, 0), (-1, -1), 12),
                ("BOTTOMPADDING", (0, 0), (-1, -1), 12),
            ]
        )
    )
    return table


def screenshot_panel(filename, title, caption, width):
    image_path = PORTFOLIO_DIR / filename
    image = Image(str(image_path))
    max_width = width - 24
    max_height = 2.45 * inch
    scale = min(max_width / image.imageWidth, max_height / image.imageHeight)
    image.drawWidth = image.imageWidth * scale
    image.drawHeight = image.imageHeight * scale
    content = [
        p(title, "CardTitle"),
        image,
        p(caption, "Caption"),
    ]
    return card(content, width)


def two_screens(left, right):
    gap = 0.22 * inch
    width = (CONTENT_W - gap) / 2
    table = Table([[screenshot_panel(*left, width), screenshot_panel(*right, width)]], colWidths=[width, width], hAlign="LEFT")
    table.setStyle(TableStyle([("VALIGN", (0, 0), (-1, -1), "TOP"), ("LEFTPADDING", (0, 0), (-1, -1), 0), ("RIGHTPADDING", (0, 0), (-1, -1), gap), ("RIGHTPADDING", (1, 0), (1, 0), 0)]))
    return table


def draw_page(canvas, doc):
    canvas.saveState()
    if doc.page == 1:
        canvas.setFillColor(NAVY)
        canvas.rect(0, 0, PAGE_W, PAGE_H, fill=1, stroke=0)
        canvas.setFillColor(TEAL)
        canvas.rect(0, PAGE_H - 0.18 * inch, PAGE_W, 0.18 * inch, fill=1, stroke=0)
    else:
        canvas.setFillColor(LIGHT_BG)
        canvas.rect(0, 0, PAGE_W, PAGE_H, fill=1, stroke=0)
        canvas.setFillColor(NAVY)
        canvas.rect(0, PAGE_H - 0.11 * inch, PAGE_W, 0.11 * inch, fill=1, stroke=0)
        canvas.setStrokeColor(LINE)
        canvas.line(MARGIN, 0.38 * inch, PAGE_W - MARGIN, 0.38 * inch)
        canvas.setFont("Helvetica", 8)
        canvas.setFillColor(MUTED)
        canvas.drawString(MARGIN, 0.2 * inch, "Travel Operations & Itinerary Builder")
        canvas.drawRightString(PAGE_W - MARGIN, 0.2 * inch, f"Portfolio case study  |  {doc.page}")
    canvas.restoreState()


story = []

# Cover
story.append(Spacer(1, 0.9 * inch))
story.append(p("PORTFOLIO CASE STUDY", "CoverKicker"))
story.append(p("Travel Operations &<br/>Itinerary Builder", "CoverTitle"))
story.append(p("A full-stack platform for agency contracts, multi-city client quotes, supplier confirmations, and branded travel documents.", "CoverSubtitle"))
story.append(Spacer(1, 0.18 * inch))
story.append(p("Your role: Full-Stack Software Engineer", "CoverMeta"))
story.append(p("Angular  |  Java Spring Boot  |  PostgreSQL  |  OpenSearch", "CoverMeta"))
story.append(Spacer(1, 1.4 * inch))
story.append(p("Prepared for Upwork portfolio presentation", "CoverMeta"))
story.append(PageBreak())

# Overview
story.append(p("PROJECT OVERVIEW", "SectionKicker"))
story.append(p("From supplier contracts to client-ready travel documents", "SectionTitle"))
story.append(p("This product brings the complete travel agency workflow into one focused workspace. Administrators manage contracted inventory and supplier confirmation, while agents create client-facing options across multiple cities and preserve every revision as an immutable quote version.", "Body"))
metrics = Table(
    [[
        [p("3", "MetricValue"), p("Role-based workspaces", "MetricLabel")],
        [p("5", "MetricValue"), p("Thailand cities in demo catalog", "MetricLabel")],
        [p("3", "MetricValue"), p("Service categories", "MetricLabel")],
        [p("V1, V2...", "MetricValue"), p("Versioned client quotes", "MetricLabel")],
    ]],
    colWidths=[CONTENT_W / 4] * 4,
)
metrics.setStyle(TableStyle([
    ("BACKGROUND", (0, 0), (-1, -1), WHITE),
    ("BOX", (0, 0), (-1, -1), 0.5, LINE),
    ("INNERGRID", (0, 0), (-1, -1), 0.5, LINE),
    ("LEFTPADDING", (0, 0), (-1, -1), 12),
    ("RIGHTPADDING", (0, 0), (-1, -1), 12),
    ("TOPPADDING", (0, 0), (-1, -1), 12),
    ("BOTTOMPADDING", (0, 0), (-1, -1), 12),
]))
story.append(metrics)
story.append(Spacer(1, 0.24 * inch))
overview_columns = Table([
    [
        card([p("BUSINESS CONTEXT", "SectionKicker"), p("Travel agencies need a reliable way to manage hotel, tour, and transport contracts while giving agents a fast, simple way to prepare options for clients.", "Body")], (CONTENT_W - 0.22 * inch) / 2),
        card([p("DELIVERED EXPERIENCE", "SectionKicker"), p("A responsive, premium workspace with role-based navigation, searchable inventory, multi-city itinerary building, immutable revisions, supplier status tracking, branded documents, and sales visibility.", "Body")], (CONTENT_W - 0.22 * inch) / 2),
    ]
], colWidths=[(CONTENT_W - 0.22 * inch) / 2] * 2)
overview_columns.setStyle(TableStyle([("VALIGN", (0, 0), (-1, -1), "TOP"), ("RIGHTPADDING", (0, 0), (0, 0), 0.11 * inch), ("LEFTPADDING", (1, 0), (1, 0), 0.11 * inch)]))
story.append(overview_columns)
story.append(Spacer(1, 0.24 * inch))
story.append(p("KEY DELIVERY AREAS", "SectionKicker"))
for item in [
    "Admin contract catalog for cities, hotels, room types, seasonal rates, tours, transport, coupons, and agent accounts.",
    "Agent search and quote workflow for dates, cities, hotel star rating, room counts, tour packages, and fixed or hourly transport.",
    "Immutable itinerary versions with price snapshots, comparison, final selection, supplier confirmation codes, voucher, invoice, and itinerary actions.",
    "JWT security, PostgreSQL and Flyway persistence, OpenSearch suggestions, responsive Angular UI, sales reports, and agent-admin chat.",
]:
    story.append(p("- " + item, "PortfolioBullet"))
story.append(PageBreak())

# Screenshots
story.append(p("PRODUCT EXPERIENCE", "SectionKicker"))
story.append(p("Role-based operations with a clear path from quote to confirmation", "SectionTitle"))
story.append(two_screens(
    ("01-admin-dashboard.jpg", "Administrator dashboard", "Operations overview with catalog, client, itinerary, payment, and sales signals.",),
    ("03-agent-dashboard.jpg", "Agent sales desk", "Agent-facing workspace with branded portal identity, package creation, client access, and sales totals.",),
))
story.append(PageBreak())
story.append(p("ADMIN OPERATIONS", "SectionKicker"))
story.append(p("Contracts and booking control", "SectionTitle"))
story.append(two_screens(
    ("02-catalog-contracts.jpg", "Supplier contract catalog", "City-wise hotel contracts with room-type pricing, star ratings, and contract management controls.",),
    ("09-admin-booking-management.jpg", "Booking management", "Admin view for searching client packages by status and travel dates while monitoring booking progress.",),
))
story.append(PageBreak())

story.append(p("AGENT WORKFLOW", "SectionKicker"))
story.append(p("Search, combine, review, and revise", "SectionTitle"))
story.append(p("The agent workflow is intentionally staged: start with travel dates, add any combination of services, review the client-facing total, and keep every meaningful change as a new version.", "Body"))
story.append(two_screens(
    ("07-client-package-search.jpg", "Client and package search", "Search clients by name, WhatsApp number, or passport, then filter open packages by status and travel dates.",),
    ("04-agent-hotel-search.jpg", "Hotel search", "Filter contracted hotels by city, dates, star rating, room count, and passenger count. Rates shown are client-facing.",),
))
story.append(PageBreak())
story.append(p("SERVICE SELECTION", "SectionKicker"))
story.append(p("Tours and transport complete the package", "SectionTitle"))
story.append(two_screens(
    ("05-agent-tour-search.jpg", "Tour package search", "City-wise tours with adult and child pricing, entry times, and package options ready for the itinerary.",),
    ("06-agent-transport-search.jpg", "Fixed and hourly transport", "Search airport transfers, city-to-city routes, and hourly or full-day vehicle options with capacity details.",),
))
story.append(PageBreak())

story.append(p("VERSION CONTROL & DOCUMENTS", "SectionKicker"))
story.append(p("Every client choice stays traceable", "SectionTitle"))
story.append(p("When a client wants a different budget, hotel, tour, date, or passenger quantity, the agent can copy the current package into a new draft. Each version keeps its own prices, line items, status, and supplier state so the options can be compared without losing history.", "Body"))
story.append(screenshot_panel(
    "08-version-comparison-documents.jpg",
    "Version comparison and document actions",
    "Compare immutable quote versions and open the client-facing itinerary, voucher, or invoice from the same workspace.",
    CONTENT_W,
))
story.append(Spacer(1, 0.25 * inch))
workflow = Table([
    [
        card([p("1  BUILD", "CardTitle"), p("Select services across Bangkok, Phuket, Chiang Mai, or other active cities.", "SmallBody")], CONTENT_W / 3 - 0.15 * inch),
        card([p("2  COMPARE", "CardTitle"), p("Create a new quote version when the client asks for different options.", "SmallBody")], CONTENT_W / 3 - 0.15 * inch),
        card([p("3  CONFIRM", "CardTitle"), p("Track item-level supplier confirmation codes before the itinerary becomes confirmed.", "SmallBody")], CONTENT_W / 3 - 0.15 * inch),
    ]
], colWidths=[CONTENT_W / 3] * 3)
workflow.setStyle(TableStyle([("VALIGN", (0, 0), (-1, -1), "TOP"), ("RIGHTPADDING", (0, 0), (-1, -1), 0.07 * inch), ("LEFTPADDING", (1, 0), (-1, -1), 0.07 * inch)]))
story.append(workflow)
story.append(PageBreak())

# Upwork copy
story.append(p("UPWORK-READY COPY", "SectionKicker"))
story.append(p("Use this copy in the project form", "SectionTitle"))
story.append(card([
    p("PROJECT TITLE", "CopyLabel"),
    p("Multi-City Travel Itinerary & Booking Operations Platform", "CopyText"),
    p("YOUR ROLE", "CopyLabel"),
    p("Full-Stack Software Engineer - Angular, Spring Boot, PostgreSQL", "CopyText"),
    p("PROJECT DESCRIPTION", "CopyLabel"),
    p("Built a travel operations platform for agencies managing contracted hotels, tours, and transport. Administrators maintain city-wise supplier contracts, room and seasonal rates, tour packages, coupons, agents, supplier confirmations, and sales reports. Agents search client-facing rates by city, dates, star rating, and service type, then combine optional services across multiple cities into versioned quotes. The platform supports revision comparison, branded itineraries, vouchers, invoices, email sharing, OpenSearch suggestions, JWT role security, responsive UI, and real-time agent-admin chat.", "CopyText"),
    p("SKILLS AND DELIVERABLES", "CopyLabel"),
    p("Angular  |  Java Spring Boot  |  PostgreSQL  |  TypeScript  |  REST API", "CopyText"),
], CONTENT_W)
)
story.append(Spacer(1, 0.25 * inch))
story.append(p("Portfolio note", "SectionKicker"))
story.append(p("The screens in this case study were captured from the local demo environment using seeded Thailand inventory and sample client records. Replace or crop any demo names and contact details before publishing publicly if needed.", "Body"))

doc = SimpleDocTemplate(
    str(OUTPUT),
    pagesize=landscape(letter),
    rightMargin=MARGIN,
    leftMargin=MARGIN,
    topMargin=0.48 * inch,
    bottomMargin=0.52 * inch,
    title="Travel Operations and Itinerary Builder - Upwork Portfolio",
    author="Ponir Saha",
)
doc.build(story, onFirstPage=draw_page, onLaterPages=draw_page)
print(OUTPUT)
