package com.example.data

import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

data class IvaaServiceItem(
    val id: String,
    val title: String,
    val category: String,
    val shortDescription: String,
    val fullOverview: String,
    val deliverables: List<String>,
    val typicalTimeline: String,
    @DrawableRes val imageRes: Int,
    val icon: ImageVector
)

data class CountryCodeOption(
    val code: String,
    val country: String,
    val expectedDigits: IntRange
)

data class PortfolioShowcaseProject(
    val id: String,
    val title: String,
    val category: String,
    val location: String,
    val area: String,
    val summary: String,
    @DrawableRes val imageRes: Int
)

object IvaaServiceCatalog {

    val countryCodes: List<CountryCodeOption> = listOf(
        CountryCodeOption("+91", "India", 10..10),
        CountryCodeOption("+971", "UAE", 9..9),
        CountryCodeOption("+1", "USA / Canada", 10..10),
        CountryCodeOption("+44", "United Kingdom", 10..11),
        CountryCodeOption("+65", "Singapore", 8..8),
        CountryCodeOption("+61", "Australia", 9..9),
        CountryCodeOption("+966", "Saudi Arabia", 9..9),
        CountryCodeOption("+60", "Malaysia", 9..10)
    )

    val serviceCategories: List<String> = listOf(
        "All",
        "Architecture",
        "Construction",
        "Interiors",
        "Renovation",
        "Advisory"
    )

    val allServices: List<IvaaServiceItem> = listOf(
        IvaaServiceItem(
            id = "architecture_planning",
            title = "Architecture & Planning",
            category = "Architecture",
            shortDescription = "Bespoke spatial master planning, facade concepts, Vastu-aligned layouts, and approval drawings.",
            fullOverview = "We shape timeless architectural forms tailored to climate, light, and lifestyle. From initial feasibility and conceptual massing to municipal approval blueprints and structural coordination, every proportion is engineered with precision.",
            deliverables = listOf(
                "Site analysis & Vastu-harmonized spatial zoning",
                "Architectural floor plans, elevations & sections",
                "Statutory approval & working drawings",
                "Facade material specification & lighting concept"
            ),
            typicalTimeline = "4 – 8 Weeks (Design Phase)",
            imageRes = R.drawable.img_onboard_welcome,
            icon = Icons.Outlined.Architecture
        ),
        IvaaServiceItem(
            id = "residential_construction",
            title = "Residential Construction",
            category = "Construction",
            shortDescription = "End-to-end luxury villa, bungalow, and custom residence construction with transparent milestones.",
            fullOverview = "Build your dream home with senior structural engineers, curated material sourcing, and disciplined site supervision. We manage excavation, RCC framing, MEP systems, waterproofing, and luxury finishing under one roof.",
            deliverables = listOf(
                "Soil testing & RCC structural engineering",
                "Quality-certified cement, steel & stone sourcing",
                "Dedicated site engineer & weekly photo reports",
                "Complete plumbing, electrical & smart-home readiness"
            ),
            typicalTimeline = "8 – 16 Months",
            imageRes = R.drawable.img_portfolio_villa,
            icon = Icons.Outlined.Villa
        ),
        IvaaServiceItem(
            id = "commercial_construction",
            title = "Commercial Construction",
            category = "Construction",
            shortDescription = "Boutique showrooms, corporate headquarters, hospitality venues, and contemporary retail spaces.",
            fullOverview = "Purpose-built commercial landmarks engineered for brand prestige, energy efficiency, and operational longevity. We coordinate structural steel, curtain glazing, HVAC, fire safety, and high-traffic luxury finishes.",
            deliverables = listOf(
                "Commercial zoning & fire-safety compliance plans",
                "High-durability structural & glass facade execution",
                "HVAC, acoustic & commercial MEP integration",
                "Scheduled phased handover for business launch"
            ),
            typicalTimeline = "6 – 14 Months",
            imageRes = R.drawable.img_portfolio_commercial,
            icon = Icons.Outlined.Business
        ),
        IvaaServiceItem(
            id = "interior_design",
            title = "Interior Design",
            category = "Interiors",
            shortDescription = "Curated travertine, warm oak millwork, architectural lighting, and bespoke luxury interiors.",
            fullOverview = "We transform interiors into calm, tactile sanctuaries using honed natural stone, fluted veneers, champagne-brass accents, and bespoke furniture designed specifically for your architecture.",
            deliverables = listOf(
                "Complete interior concept & material mood boards",
                "Custom millwork, ceiling & architectural lighting plans",
                "Furniture, drapery & soft-furnishing curation",
                "End-to-end site styling & handover"
            ),
            typicalTimeline = "8 – 16 Weeks",
            imageRes = R.drawable.img_portfolio_interior,
            icon = Icons.Outlined.Chair
        ),
        IvaaServiceItem(
            id = "home_renovation",
            title = "Home Renovation",
            category = "Renovation",
            shortDescription = "Complete structural remodeling, layout modernization, waterproofing, and luxury home upgrades.",
            fullOverview = "Reimagine your existing residence without losing its soul. Our renovation specialists upgrade dated layouts into sunlit open-plan spaces with fresh flooring, modernized plumbing/wiring, and elevated facades.",
            deliverables = listOf(
                "Structural assessment & safe demolition planning",
                "Open-plan wall reconfiguration & flooring replacement",
                "Complete electrical rewiring & bathroom modernization",
                "Fresh exterior facade uplift & waterproofing"
            ),
            typicalTimeline = "6 – 14 Weeks",
            imageRes = R.drawable.img_onboard_construction,
            icon = Icons.Outlined.HomeRepairService
        ),
        IvaaServiceItem(
            id = "office_renovation",
            title = "Office Renovation",
            category = "Renovation",
            shortDescription = "Executive workspaces, boardrooms, reception lounges, and ergonomic commercial transformations.",
            fullOverview = "Elevate workplace productivity and client impression with refined executive offices, acoustic glass cabins, biophilic lounges, and seamless IT/lighting infrastructure delivered with minimal downtime.",
            deliverables = listOf(
                "Workplace space-planning & ergonomic zoning",
                "Acoustic glass partitions & executive boardrooms",
                "Branded reception & waiting lounge design",
                "Fast-track weekend/phased execution options"
            ),
            typicalTimeline = "4 – 10 Weeks",
            imageRes = R.drawable.img_portfolio_commercial,
            icon = Icons.Outlined.CorporateFare
        ),
        IvaaServiceItem(
            id = "kitchen_design",
            title = "Kitchen Design",
            category = "Interiors",
            shortDescription = "Honed marble waterfall islands, ergonomic work triangles, and European-grade cabinetry.",
            fullOverview = "Sculptural yet deeply functional luxury kitchens engineered with moisture-resistant marine-grade carcasses, soft-close German hardware, quartz/marble countertops, and concealed task lighting.",
            deliverables = listOf(
                "Ergonomic layout (Island, L-Shape, Parallel, U-Shape)",
                "Moisture-proof cabinetry with Blum/Hettich hardware",
                "Built-in appliance & chimney/hob integration",
                "Quartz, granite, or Calacatta marble countertop work"
            ),
            typicalTimeline = "4 – 7 Weeks",
            imageRes = R.drawable.img_service_kitchen_modular,
            icon = Icons.Outlined.Kitchen
        ),
        IvaaServiceItem(
            id = "bedroom_design",
            title = "Bedroom Design",
            category = "Interiors",
            shortDescription = "Restful master suites with walk-in wardrobes, upholstered panelling, and layered mood lighting.",
            fullOverview = "Private luxury retreats designed for serenity. We craft custom fluted headboards, floor-to-ceiling wardrobes, vanity niches, and dimmable warm ambient lighting for effortless comfort.",
            deliverables = listOf(
                "Custom bed-back wall panelling & lighting scenes",
                "Walk-in closets & soft-close sliding wardrobes",
                "Dressing consoles, study corners & linen curation",
                "Acoustic drapery & blackout window treatments"
            ),
            typicalTimeline = "3 – 6 Weeks",
            imageRes = R.drawable.img_service_bedroom_3d,
            icon = Icons.Outlined.Bed
        ),
        IvaaServiceItem(
            id = "living_room_design",
            title = "Living Room Design",
            category = "Interiors",
            shortDescription = "Statement double-height lounges, travertine media walls, bespoke seating, and gallery lighting.",
            fullOverview = "Make an unforgettable first impression. Our living rooms balance architectural poise with everyday warmth—featuring sculptural feature walls, tailored sofas, cove ceilings, and curated art framing.",
            deliverables = listOf(
                "Feature stone/veneer TV & fireplace walls",
                "Bespoke sofa, coffee table & rug choreography",
                "False ceiling with concealed warm architectural coves",
                "Foyer entry console & statement lighting fixtures"
            ),
            typicalTimeline = "4 – 8 Weeks",
            imageRes = R.drawable.img_portfolio_interior,
            icon = Icons.Outlined.Weekend
        ),
        IvaaServiceItem(
            id = "modular_interiors",
            title = "Modular Interiors",
            category = "Interiors",
            shortDescription = "Factory-finished precision wardrobes, kitchens, crockery units, and concealed storage systems.",
            fullOverview = "Engineered in state-of-the-art manufacturing facilities for millimeter precision, seamless edge-banding, faster on-site installation, and long-term structural durability.",
            deliverables = listOf(
                "Factory-finished BWP plywood & HDHMR modules",
                "Anti-scratch acrylic, PU lacquer & fluted laminates",
                "Precision CNC installation with minimal site dust",
                "Dedicated hardware & workmanship warranty"
            ),
            typicalTimeline = "4 – 6 Weeks",
            imageRes = R.drawable.img_service_kitchen_modular,
            icon = Icons.Outlined.ViewQuilt
        ),
        IvaaServiceItem(
            id = "turnkey_projects",
            title = "Turnkey Projects",
            category = "Construction",
            shortDescription = "Single-point accountability from architectural concept and construction to final key handover.",
            fullOverview = "Experience complete peace of mind with IVAA's flagship turnkey delivery. One dedicated studio handles architecture, approvals, civil construction, interiors, vendor procurement, and quality sign-off.",
            deliverables = listOf(
                "Fixed milestone schedule & transparent BOQ pricing",
                "Complete architecture, civil, MEP & luxury interiors",
                "Live progress updates & milestone approvals in-app",
                "Move-in ready handover with full documentation"
            ),
            typicalTimeline = "6 – 18 Months",
            imageRes = R.drawable.img_onboard_construction,
            icon = Icons.Outlined.Key
        ),
        IvaaServiceItem(
            id = "3d_design_visualization",
            title = "3D Design & Visualization",
            category = "Architecture",
            shortDescription = "Photorealistic 3D architectural renders, daylight simulations, and immersive walkthroughs.",
            fullOverview = "See every texture, shadow, and material pairing before construction begins. Our studio produces ultra-realistic 3D exterior elevations, interior perspectives, and virtual walkthroughs so you decide with confidence.",
            deliverables = listOf(
                "Photorealistic 4K exterior & interior 3D renders",
                "Material, stone & lighting variation studies",
                "Interactive room-by-room visual walkthroughs",
                "Design revisions prior to site execution"
            ),
            typicalTimeline = "1 – 3 Weeks",
            imageRes = R.drawable.img_service_bedroom_3d,
            icon = Icons.Outlined.ViewInAr
        ),
        IvaaServiceItem(
            id = "consultation_services",
            title = "Consultation Services",
            category = "Advisory",
            shortDescription = "One-on-one studio sessions for plot evaluation, budget planning, Vastu review, and design direction.",
            fullOverview = "Begin your journey with clarity. Meet directly with IVAA's principal architects to evaluate land potential, estimate realistic build budgets, review existing plans, and define your design brief.",
            deliverables = listOf(
                "Plot feasibility & FSI / setback assessment",
                "Preliminary project budget & timeline roadmap",
                "Floor-plan critique & Vastu alignment advice",
                "Material selection & contractor evaluation guidance"
            ),
            typicalTimeline = "60 – 90 Min Studio / Site Session",
            imageRes = R.drawable.img_onboard_welcome,
            icon = Icons.Outlined.EventAvailable
        )
    )

    val signaturePortfolio: List<PortfolioShowcaseProject> = listOf(
        PortfolioShowcaseProject(
            id = "port_villa",
            title = "The Limestone Courtyard Villa",
            category = "Residential Architecture",
            location = "East Coast Road, Chennai",
            area = "6,400 sq.ft",
            summary = "Cantilevered travertine roofs framing a central reflecting courtyard, passive cross-ventilation, and bespoke teak joinery.",
            imageRes = R.drawable.img_portfolio_villa
        ),
        PortfolioShowcaseProject(
            id = "port_interior",
            title = "Ivory Travertine Residence",
            category = "Luxury Interior Design",
            location = "Boat Club Road",
            area = "4,850 sq.ft",
            summary = "Honed Italian marble flooring, fluted white oak millwork, champagne-brass inlays, and warm cove-lit living galleries.",
            imageRes = R.drawable.img_portfolio_interior
        ),
        PortfolioShowcaseProject(
            id = "port_kitchen",
            title = "The Calacatta Atelier Kitchen",
            category = "Modular & Bespoke Kitchen",
            location = "Adyar Residence",
            area = "1,150 sq.ft Dining & Kitchen",
            summary = "Monolithic marble waterfall island paired with concealed appliance walls and warm brass architectural fixtures.",
            imageRes = R.drawable.img_service_kitchen_modular
        ),
        PortfolioShowcaseProject(
            id = "port_commercial",
            title = "Atelier Monolith Flagship",
            category = "Commercial Architecture",
            location = "Nungambakkam High Road",
            area = "9,200 sq.ft",
            summary = "Double-height sculptural stone atrium engineered for natural daylight, gallery displays, and executive suites.",
            imageRes = R.drawable.img_portfolio_commercial
        ),
        PortfolioShowcaseProject(
            id = "port_suite",
            title = "The Travertine Sanctuary Suite",
            category = "Bedroom & 3D Visualization",
            location = "Poes Garden",
            area = "3,900 sq.ft Penthouse",
            summary = "Serene natural-stone master suite with acoustic linen panels, walk-in dressing room, and diffused daylight.",
            imageRes = R.drawable.img_service_bedroom_3d
        )
    )
}
