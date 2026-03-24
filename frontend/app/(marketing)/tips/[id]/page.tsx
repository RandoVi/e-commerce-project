'use client';

import { useState } from 'react';
import Link from 'next/link';
import MainSection from '../../../components/HomePage/HomePage';
import styles from '../../../../styles/pages.module.css';

const articles: Record<number, any> = {
    1: {
        id: 1,
        title: "10 Essential Items for Your First Camping Trip",
        excerpt: "New to camping? Make sure you don't forget these must-have items that will make your outdoor experience comfortable and safe.",
        category: "Beginner",
        date: "Jan 15, 2026",
        readTime: "5 min read",
        image: "https://picsum.photos/800/600?random=1",
        content: `
            <p>Starting your camping journey can be both exciting and overwhelming. To ensure your first experience is comfortable and memorable, here are ten essential items you absolutely must bring.</p>
            
            <h2>1. A Quality Tent</h2>
            <p>Your shelter is your sanctuary in the wilderness. Invest in a tent that suits your climate and group size. A 3-season tent works for most conditions and typically accommodates 2-4 people comfortably.</p>
            
            <h2>2. Sleeping Bag</h2>
            <p>Choose a sleeping bag with a temperature rating appropriate for the season. Don't compromise on quality here—a warm sleeping bag can mean the difference between a great night's rest and a miserable experience.</p>
            
            <h2>3. Sleeping Pad</h2>
            <p>Sleeping pads provide insulation from ground cold and add crucial comfort. They also make your tent setup more compact and portable.</p>
            
            <h2>4. Headlamp or Flashlight</h2>
            <p>A hands-free light source is essential for nighttime activities around camp. LED headlamps are particularly useful and energy-efficient.</p>
            
            <h2>5. Cooking Equipment</h2>
            <p>Pack a camp stove, fuel, cooking pots, and utensils. Don't forget a lighter or matches to ignite your stove. Simple is often best for camping meals.</p>
            
            <h2>6. Food and Water</h2>
            <p>Bring more food than you think you'll need, and always have adequate water storage. A water filter or purification tablets can be lifesavers.</p>
            
            <h2>7. Backpack</h2>
            <p>For day hikes from your campsite, a 20-30 liter backpack is ideal. Make sure it has good padding and hip support.</p>
            
            <h2>8. First Aid Kit</h2>
            <p>Pack a comprehensive first aid kit with blister treatments, pain relievers, and any personal medications you might need.</p>
            
            <h2>9. Navigation</h2>
            <p>Always know where you are. Bring a map and compass, or ensure your phone has offline maps downloaded.</p>
            
            <h2>10. Weather-Appropriate Clothing</h2>
            <p>Layer your clothing so you can adapt to temperature changes. Include a waterproof jacket regardless of the forecast.</p>
            
            <p>With these essentials packed and ready, you're set for an amazing first camping adventure!</p>
        `
    },
    2: {
        id: 2,
        title: "How to Choose the Perfect Hiking Boots",
        excerpt: "Your feet are your most important tool on the trail. Learn how to find boots that fit perfectly and last for years.",
        category: "Gear Guide",
        date: "Jan 10, 2026",
        readTime: "7 min read",
        image: "https://picsum.photos/800/600?random=2",
        content: `
            <p>Hiking boots are a crucial investment for any outdoor enthusiast. Poorly fitting boots can ruin your hiking experience, while the right pair can carry you thousands of miles in comfort.</p>
            
            <h2>Fit is Everything</h2>
            <p>The most important factor in choosing hiking boots is fit. Your heel should have minimal movement, and there should be a thumb's width of space at the front of the boot. Try boots on in the afternoon when your feet are slightly swollen.</p>
            
            <h2>Consider Your Hiking Style</h2>
            <p>Day hikers benefit from lightweight boots or even trail runners. Multi-day backpackers need more support and durability. Consider the terrain and weight you'll be carrying.</p>
            
            <h2>Material Matters</h2>
            <p>Leather boots are durable and traditional. Synthetic materials are lighter and dry faster. Hybrid options combine benefits of both. Choose based on your climate and preferences.</p>
            
            <h2>Insulation and Waterproofing</h2>
            <p>For summer hiking, breathable uninsulated boots are fine. Winter hikers need insulation. Waterproofing is important for wet climates but can reduce breathability.</p>
            
            <h2>Break Them In</h2>
            <p>Never wear new boots on a major hike. Spend several weeks breaking them in with shorter walks and local trails.</p>
            
            <h2>Invest in Quality</h2>
            <p>Good hiking boots cost more upfront but last far longer and provide better support. Consider it an investment in your comfort and safety on the trail.</p>
        `
    },
    3: {
        id: 3,
        title: "Leave No Trace: 7 Principles Every Camper Should Know",
        excerpt: "Protect our wild spaces for future generations by following these essential outdoor ethics guidelines.",
        category: "Ethics",
        date: "Jan 5, 2026",
        readTime: "6 min read",
        image: "https://picsum.photos/800/600?random=3",
        content: `
            <p>Leave No Trace is an outdoor ethics framework designed to minimize your impact on natural areas. These seven principles should guide every outdoor adventure.</p>
            
            <h2>Plan and Prepare</h2>
            <p>Proper planning helps you avoid mistakes that damage the environment. Know the regulations, understand the terrain, and be prepared for emergencies.</p>
            
            <h2>Travel and Camp on Durable Surfaces</h2>
            <p>Stay on established trails and camp on sites that can withstand impacts. In pristine areas, spread out to avoid creating new trails.</p>
            
            <h2>Dispose of Waste Properly</h2>
            <p>Pack out all trash, including microtrash. Use established facilities or dig catholes 200+ feet from water sources for human waste.</p>
            
            <h2>Leave What You Find</h2>
            <p>Don't collect plants, artifacts, or rocks. Leave the environment in the condition you found it for others to enjoy.</p>
            
            <h2>Minimize Campfire Impacts</h2>
            <p>Use a camp stove instead of fires when possible. If fires are appropriate, use established rings and burn only dead wood.</p>
            
            <h2>Respect Wildlife</h2>
            <p>Observe animals from a distance and never feed them. Store food properly and minimize noise.</p>
            
            <h2>Be Considerate of Others</h2>
            <p>Keep noise levels down, yield to others on trails, and camp away from high-traffic areas when possible.</p>
        `
    },
    4: {
        id: 4,
        title: "Winter Camping: Stay Warm in Cold Conditions",
        excerpt: "Don't let cold weather keep you indoors. Master these techniques for comfortable winter camping adventures.",
        category: "Advanced",
        date: "Dec 28, 2025",
        readTime: "8 min read",
        image: "https://picsum.photos/800/600?random=4",
        content: `
            <p>Winter camping is an incredible experience that offers solitude, pristine beauty, and the unique challenge of camping in cold. With the right preparation, you can stay warm and comfortable.</p>
            
            <h2>Invest in Winter Gear</h2>
            <p>A winter-rated sleeping bag (rated for at least -10°F) is non-negotiable. Pair it with a closed-cell foam sleeping pad for insulation from the cold ground.</p>
            
            <h2>Tent Selection</h2>
            <p>Use a 4-season tent designed for winter camping. These tents have stronger frames to handle snow and reduced ventilation to retain heat.</p>
            
            <h2>Clothing Strategy</h2>
            <p>Wear multiple insulating layers. Avoid cotton which loses insulation when wet—choose merino wool or synthetic materials instead.</p>
            
            <h2>Hydration and Nutrition</h2>
            <p>Your body burns extra calories staying warm, so eat more than usual. Stay hydrated, but remember that water freezes, so use insulated bottles.</p>
            
            <h2>Emergency Preparedness</h2>
            <p>Always file a winter trip plan with someone. Know the signs of hypothermia and have emergency supplies, including a backup heat source.</p>
            
            <h2>Site Selection</h2>
            <p>Choose a site protected from wind and avalanche risk. Avoid dead trees that could drop branches under snow weight.</p>
        `
    },
    5: {
        id: 5,
        title: "Campfire Cooking: 15 Easy Recipes",
        excerpt: "Elevate your camp meals beyond hot dogs and s'mores with these delicious and easy-to-make recipes.",
        category: "Cooking",
        date: "Dec 20, 2025",
        readTime: "10 min read",
        image: "https://picsum.photos/800/600?random=5",
        content: `
            <p>Campfire food doesn't have to be bland or complicated. With simple ingredients and techniques, you can create delicious meals that enhance your camping experience.</p>
            
            <h2>One-Pot Pasta Primavera</h2>
            <p>Cook pasta in one pot with canned vegetables and seasonings. It's easy, filling, and everyone loves it. Add fresh basil if available.</p>
            
            <h2>Foil Packet Fish</h2>
            <p>Wrap fish fillets with vegetables in foil and cook them in the coals. The foil keeps everything moist and cleanup is minimal.</p>
            
            <h2>Campfire Chili</h2>
            <p>Make a hearty chili with canned beans, ground meat, and seasonings. It actually tastes better after simmering for hours by the fire.</p>
            
            <h2>Dutch Oven Bread</h2>
            <p>Yes, you can bake bread over a campfire! A Dutch oven and some basic dough makes fresh bread that everyone will remember.</p>
            
            <h2>Berry Cobbler</h2>
            <p>Top fresh berries with biscuit dough and bake in a Dutch oven for a delicious dessert that's surprisingly easy to make.</p>
            
            <h2>Pro Tips</h2>
            <p>Prep ingredients at home in containers. Use canned goods for longer shelf life. Keep seasoning packets for easy flavoring. Practice recipes at home first.</p>
        `
    },
    6: {
        id: 6,
        title: "Backpacking Light: Reduce Your Pack Weight",
        excerpt: "Every ounce counts on long trails. Learn how to cut weight without sacrificing comfort or safety.",
        category: "Gear Guide",
        date: "Dec 15, 2025",
        readTime: "9 min read",
        image: "https://picsum.photos/800/600?random=6",
        content: `
            <p>Lighter backpacks mean less fatigue, fewer injuries, and more enjoyment on the trail. Ultralight backpacking is a strategy for packing efficiently without sacrificing essentials.</p>
            
            <h2>Start with Gear</h2>
            <p>Your backpack, tent, and sleeping bag account for most weight. Investing in ultralight versions of these items has the biggest impact.</p>
            
            <h2>The Quilt Advantage</h2>
            <p>Consider switching from sleeping bags to quilts. They're lighter, more versatile, and perform better in variable temperatures.</p>
            
            <h2>Cook System</h2>
            <p>Use a small canister stove with a lightweight pot. This is significantly lighter than traditional camp stove systems and works great for backpacking.</p>
            
            <h2>Clothing Optimization</h2>
            <p>Wear your heaviest items instead of packing them. Choose multifunctional pieces that work in various conditions.</p>
            
            <h2>Food Efficiency</h2>
            <p>Choose high-calorie-density foods. Dehydrated meals weigh less than freeze-dried options and are usually cheaper.</p>
            
            <h2>Minimal but Sufficient</h2>
            <p>Cut unnecessary items but don't compromise on safety and comfort. The goal is efficiency, not deprivation.</p>
        `
    }
};

export default function ArticleDetail({ params }: { params: { id: string } }) {
    const articleId = parseInt(params.id);
    const article = articles[articleId];

    if (!article) {
        return (
            <MainSection>
                <div className={styles.notFound}>
                    <h1>Article Not Found</h1>
                    <p>The article you're looking for doesn't exist.</p>
                    <Link href="/tips" className={styles.backLink}>
                        ← Back to All Articles
                    </Link>
                </div>
            </MainSection>
        );
    }

    return (
        <MainSection>
            <div className={styles.articleDetailContainer}>
                <Link href="/tips" className={styles.backLink}>
                    ← Back to All Articles
                </Link>

                <article className={styles.articleDetail}>
                    <div
                        className={styles.articleDetailImage}
                        style={{ backgroundImage: `url(${article.image})` }}
                    >
                        <span className={styles.articleCategory}>{article.category}</span>
                    </div>

                    <div className={styles.articleDetailContent}>
                        <h1>{article.title}</h1>

                        <div className={styles.articleDetailsHeader}>
                            <span>{article.date}</span>
                            <span>{article.readTime}</span>
                        </div>

                        <div className={styles.articleBody}>
                            <div dangerouslySetInnerHTML={{ __html: article.content }} />
                        </div>

                        <div className={styles.articleFooter}>
                            <Link href="/tips" className={styles.backLink}>
                                ← Back to All Articles
                            </Link>
                        </div>
                    </div>
                </article>
            </div>
        </MainSection>
    );
}
