INSERT INTO categories (id, name, slug, description) VALUES
('10000000-0000-0000-0000-000000000001','Visage','visage','Nettoyants, hydratants et soins ciblés pour le visage.'),
('10000000-0000-0000-0000-000000000002','Cheveux','cheveux','Shampooings, masques et soins adaptés à tous les cheveux.'),
('10000000-0000-0000-0000-000000000003','Corps','corps','Hydratation et soins quotidiens pour le corps.'),
('10000000-0000-0000-0000-000000000004','Hygiène','hygiene','Les essentiels pour une hygiène douce et efficace.'),
('10000000-0000-0000-0000-000000000005','Bien-être','bien-etre','Produits sélectionnés pour votre confort au quotidien.'),
('10000000-0000-0000-0000-000000000006','Maquillage','maquillage','Maquillage et accessoires pour révéler votre beauté.'),
('10000000-0000-0000-0000-000000000007','Bébé & Maman','bebe-maman','Des soins doux pour les mamans et les tout-petits.'),
('10000000-0000-0000-0000-000000000008','Hommes','hommes','Soins du visage, du corps et des cheveux pour hommes.');

INSERT INTO products (id,category_id,name,slug,brand,description,price_gnf,stock_quantity,status,is_featured) VALUES
('20000000-0000-0000-0000-000000000001','10000000-0000-0000-0000-000000000001','Nettoyant visage hydratant','cerave-nettoyant-visage','CeraVe','Un nettoyant doux qui élimine les impuretés sans altérer la barrière protectrice de la peau.',120000,24,'ACTIVE',true),
('20000000-0000-0000-0000-000000000002','10000000-0000-0000-0000-000000000003','Lait hydratant nourrissant','nivea-lait-hydratant','Nivea','Un lait corps nourrissant pour une peau douce et hydratée tout au long de la journée.',80000,18,'ACTIVE',true),
('20000000-0000-0000-0000-000000000003','10000000-0000-0000-0000-000000000001','Gel nettoyant purifiant','garnier-gel-nettoyant','Garnier','Un gel frais pour nettoyer la peau et réduire visiblement les impuretés.',75000,12,'ACTIVE',true),
('20000000-0000-0000-0000-000000000004','10000000-0000-0000-0000-000000000003','Crème cacao réparatrice','vaseline-creme-cacao','Vaseline','Une crème riche au beurre de cacao pour nourrir les zones sèches.',60000,30,'ACTIVE',true),
('20000000-0000-0000-0000-000000000005','10000000-0000-0000-0000-000000000001','Crème hydratante visage','eucerin-creme-hydratante','Eucerin','Hydratation durable pour les peaux sensibles et déshydratées.',150000,7,'ACTIVE',true),
('20000000-0000-0000-0000-000000000006','10000000-0000-0000-0000-000000000004','Pain de beauté original','dove-pain-de-beaute','Dove','Un soin lavant doux enrichi en agents hydratants pour un usage quotidien.',45000,0,'ACTIVE',true);

INSERT INTO product_images (product_id,url,alt_text,sort_order,is_primary) VALUES
('20000000-0000-0000-0000-000000000001','/products/cerave.jpeg','Nettoyant visage CeraVe',0,true),
('20000000-0000-0000-0000-000000000002','/products/nivea.jpeg','Lait hydratant Nivea',0,true),
('20000000-0000-0000-0000-000000000003','/products/garnier.jpeg','Gel nettoyant Garnier',0,true),
('20000000-0000-0000-0000-000000000004','/products/vaseline.jpeg','Crème cacao Vaseline',0,true),
('20000000-0000-0000-0000-000000000005','/products/eucerin.jpeg','Crème hydratante Eucerin',0,true),
('20000000-0000-0000-0000-000000000006','/products/dove.jpeg','Pain de beauté Dove',0,true);
